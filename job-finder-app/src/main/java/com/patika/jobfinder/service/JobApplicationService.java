package com.patika.jobfinder.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.DuplicateResourceException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.exception.ResourceNotFoundException;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobApplicationSpecifications;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.event.ApplicationChangedEvent;
import com.patika.jobfinder.service.match.MatchResult;

/**
 * Application workflow: seeker applies or withdraws, company reviews and updates status.
 */
@Service
public class JobApplicationService {

    private static final Logger log = LoggerFactory.getLogger(JobApplicationService.class);

    private final JobApplicationRepository jobApplicationRepository;
    private final JobPostingRepository jobPostingRepository;
    private final JobSeekerRepository jobSeekerRepository;
    private final AdminRepository adminRepository;
    private final ApplicationReferenceGenerator referenceGenerator;
    private final AuditService auditService;
    private final ViewMapper viewMapper;
    private final JobMatchService jobMatchService;
    private final ApplicationEventPublisher eventPublisher;

    public JobApplicationService(JobApplicationRepository jobApplicationRepository,
                                 JobPostingRepository jobPostingRepository,
                                 JobSeekerRepository jobSeekerRepository,
                                 AdminRepository adminRepository,
                                 ApplicationReferenceGenerator referenceGenerator,
                                 AuditService auditService,
                                 ViewMapper viewMapper,
                                 JobMatchService jobMatchService,
                                 ApplicationEventPublisher eventPublisher) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.jobSeekerRepository = jobSeekerRepository;
        this.adminRepository = adminRepository;
        this.referenceGenerator = referenceGenerator;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
        this.jobMatchService = jobMatchService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public JobApplication apply(Long postingId, Long jobSeekerId, String coverLetter, String ipAddress) {
        JobPosting posting = jobPostingRepository.findByIdForUpdate(postingId)
                .orElseThrow(() -> new ResourceNotFoundException("İlan bulunamadı: " + postingId));
        if (posting.getStatus() != PostingStatus.OPEN) {
            throw new BusinessException(ErrorCode.INVALID_POSTING_STATE,
                    "İlan kapalı olduğu için başvuru yapılamaz.");
        }

        JobSeeker seeker = jobSeekerRepository.findByIdForUpdate(jobSeekerId)
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + jobSeekerId));
        if (seeker.isBlocked()) {
            throw new BusinessException(ErrorCode.ACCOUNT_BLOCKED,
                    "Hesabınız bloke durumda. Şirket ile iletişime geçin.");
        }
        if (jobApplicationRepository.existsByPostingIdAndApplicantId(postingId, jobSeekerId)) {
            throw new DuplicateResourceException("Bu ilana zaten başvurdunuz.");
        }

        String letter = normalizeCoverLetter(coverLetter);
        JobApplication application = jobApplicationRepository.save(JobApplication.builder()
                .referenceNo(referenceGenerator.next())
                .posting(posting)
                .applicant(seeker)
                .status(ApplicationStatus.PENDING)
                .coverLetter(letter)
                .updatedAt(LocalDateTime.now())
                .build());

        auditService.recordApplicationSubmitted(application, ipAddress);
        publishApplicationEvent(application);
        log.info("Application submitted: ref={}, postingId={}, seeker={}",
                application.getReferenceNo(), postingId, seeker.getUsername());
        return application;
    }

    @Transactional
    public JobApplication withdraw(Long applicationId, Long jobSeekerId, String ipAddress) {
        JobApplication application = jobApplicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Başvuru bulunamadı: " + applicationId));
        if (!application.getApplicant().getId().equals(jobSeekerId)) {
            throw new ResourceNotFoundException("Başvuru bulunamadı: " + applicationId);
        }
        application.withdraw();
        jobApplicationRepository.save(application);
        auditService.recordApplicationWithdrawn(application, ipAddress);
        publishApplicationEvent(application);
        log.info("Application withdrawn: ref={}, seekerId={}", application.getReferenceNo(), jobSeekerId);
        return application;
    }

    @Transactional
    public JobApplication updateStatus(Long applicationId, ApplicationStatus targetStatus,
                                       String adminUsername, String ipAddress) {
        JobApplication application = jobApplicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Başvuru bulunamadı: " + applicationId));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Şirket hesabı bulunamadı: " + adminUsername));

        ApplicationStatus previous = application.getStatus();
        application.changeStatus(targetStatus, admin, LocalDateTime.now());
        jobApplicationRepository.save(application);
        auditService.recordApplicationStatusChanged(application, previous, admin, ipAddress);
        publishApplicationEvent(application);
        log.info("Application status changed: ref={}, {} -> {}",
                application.getReferenceNo(), previous, application.getStatus());
        return application;
    }

    @Transactional(readOnly = true)
    public Page<JobApplicationView> findForSeeker(Long jobSeekerId, ApplicationStatus status, Pageable pageable) {
        Specification<JobApplication> specification = JobApplicationSpecifications.forApplicant(jobSeekerId)
                .and(JobApplicationSpecifications.hasStatus(status));
        return jobApplicationRepository.findAll(specification, pageable)
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)));
    }

    @Transactional(readOnly = true)
    public Page<JobApplicationView> findForAdmin(Long companyId, ApplicationStatus status,
                                                 Long postingId, Pageable pageable) {
        Specification<JobApplication> specification = JobApplicationSpecifications.belongsToCompany(companyId)
                .and(JobApplicationSpecifications.hasStatus(status))
                .and(JobApplicationSpecifications.forPosting(postingId));
        return jobApplicationRepository.findAll(specification, pageable)
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)));
    }

    @Transactional(readOnly = true)
    public List<JobApplicationView> findByPosting(Long postingId) {
        return jobApplicationRepository.findByPostingId(postingId)
                .stream()
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobApplicationView> recentForSeeker(Long jobSeekerId, int limit) {
        return jobApplicationRepository
                .findRecentByApplicantId(jobSeekerId, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobApplicationView> recentForAdmin(Long companyId, int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<JobApplication> specification = JobApplicationSpecifications.belongsToCompany(companyId);
        return jobApplicationRepository.findAll(specification, pageable)
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)))
                .getContent();
    }

    @Transactional(readOnly = true)
    public Optional<JobApplicationView> findByPostingAndApplicant(Long postingId, Long jobSeekerId) {
        return jobApplicationRepository.findByPostingIdAndApplicantId(postingId, jobSeekerId)
                .map(application -> viewMapper.toApplicationView(application, matchScore(application)));
    }

    @Transactional(readOnly = true)
    public List<JobApplicationFileRecord> exportRecords(Long companyId) {
        return jobApplicationRepository.findAllByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(viewMapper::toApplicationFileRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countByCompany(Long companyId) {
        return jobApplicationRepository.countByCompanyId(companyId);
    }

    @Transactional(readOnly = true)
    public long countPendingByCompany(Long companyId) {
        return jobApplicationRepository.countByCompanyIdAndStatus(companyId, ApplicationStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long countByApplicant(Long jobSeekerId) {
        return jobApplicationRepository.countByApplicantId(jobSeekerId);
    }

    @Transactional(readOnly = true)
    public long countByApplicantAndStatus(Long jobSeekerId, ApplicationStatus status) {
        return jobApplicationRepository.countByApplicantIdAndStatus(jobSeekerId, status);
    }

    private Integer matchScore(JobApplication application) {
        if (application.getApplicant() == null || application.getPosting() == null) {
            return null;
        }
        MatchResult match = jobMatchService.evaluate(application.getApplicant(), application.getPosting());
        return match.score();
    }

    private String normalizeCoverLetter(String coverLetter) {
        if (coverLetter == null || coverLetter.isBlank()) {
            return null;
        }
        String trimmed = coverLetter.trim();
        return trimmed.length() > 1000 ? trimmed.substring(0, 1000) : trimmed;
    }

    private void publishApplicationEvent(JobApplication application) {
        eventPublisher.publishEvent(new ApplicationChangedEvent(
                LocalDateTime.now(),
                application.getReferenceNo(),
                application.getPosting() != null ? application.getPosting().getTitle() : "",
                application.getApplicant() != null ? application.getApplicant().getUsername() : "",
                application.getStatus(),
                application.getCoverLetter()));
    }
}
