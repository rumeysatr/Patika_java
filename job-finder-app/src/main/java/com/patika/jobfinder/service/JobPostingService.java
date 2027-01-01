package com.patika.jobfinder.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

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
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.exception.ResourceNotFoundException;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobPostingRepository;
import com.patika.jobfinder.repository.JobPostingSpecifications;
import com.patika.jobfinder.service.command.JobPostingCommand;
import com.patika.jobfinder.service.event.JobPostingChangedEvent;
import com.patika.jobfinder.service.match.MatchResult;
import com.patika.jobfinder.util.MoneyFormatter;

/**
 * Job posting management (company side) and the open job board queries with match scores
 * for job seekers.
 */
@Service
public class JobPostingService {

    private static final Logger log = LoggerFactory.getLogger(JobPostingService.class);

    private final JobPostingRepository jobPostingRepository;
    private final AdminRepository adminRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;
    private final JobMatchService jobMatchService;
    private final ApplicationEventPublisher eventPublisher;

    public JobPostingService(JobPostingRepository jobPostingRepository,
                             AdminRepository adminRepository,
                             JobApplicationRepository jobApplicationRepository,
                             AuditService auditService,
                             ViewMapper viewMapper,
                             JobMatchService jobMatchService,
                             ApplicationEventPublisher eventPublisher) {
        this.jobPostingRepository = jobPostingRepository;
        this.adminRepository = adminRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
        this.jobMatchService = jobMatchService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public JobPosting create(JobPostingCommand command, String adminUsername, String ipAddress) {
        Admin admin = findAdmin(adminUsername);
        validate(command);
        JobPosting posting = jobPostingRepository.save(JobPosting.builder()
                .title(command.title().trim())
                .company(admin)
                .field(command.field())
                .city(command.city())
                .employmentType(command.employmentType())
                .minExperienceYears(command.minExperienceYears())
                .requiredEducation(command.requiredEducation())
                .militaryRequired(command.militaryRequired())
                .skills(trimToNull(command.skills()))
                .description(command.description().trim())
                .salaryMin(command.salaryMin())
                .salaryMax(command.salaryMax())
                .status(PostingStatus.OPEN)
                .build());

        auditService.recordPostingCreated(posting, admin, ipAddress);
        publishPostingEvent(posting, PostingStatus.OPEN);
        log.info("Job posting created: id={}, title={}", posting.getId(), posting.getTitle());
        return posting;
    }

    @Transactional
    public JobPosting update(Long postingId, JobPostingCommand command, String adminUsername, String ipAddress) {
        Admin admin = findAdmin(adminUsername);
        JobPosting posting = lockPosting(postingId);
        verifyCompany(posting, admin);
        validate(command);

        List<String> changes = new ArrayList<>();
        String title = command.title().trim();
        if (!posting.getTitle().equals(title)) {
            changes.add("Başlık: " + posting.getTitle() + " → " + title);
            posting.setTitle(title);
        }
        if (posting.getField() != command.field()) {
            changes.add("Alan: " + posting.getField().getLabel() + " → " + command.field().getLabel());
            posting.setField(command.field());
        }
        if (posting.getCity() != command.city()) {
            changes.add("Şehir: " + posting.getCity().getLabel() + " → " + command.city().getLabel());
            posting.setCity(command.city());
        }
        if (posting.getEmploymentType() != command.employmentType()) {
            changes.add("Çalışma türü: " + posting.getEmploymentType().getLabel()
                    + " → " + command.employmentType().getLabel());
            posting.setEmploymentType(command.employmentType());
        }
        if (posting.getMinExperienceYears() != command.minExperienceYears()) {
            changes.add("Minimum deneyim: " + posting.getMinExperienceYears()
                    + " → " + command.minExperienceYears());
            posting.setMinExperienceYears(command.minExperienceYears());
        }
        if (posting.getRequiredEducation() != command.requiredEducation()) {
            changes.add("Eğitim: " + posting.getRequiredEducation().getLabel()
                    + " → " + command.requiredEducation().getLabel());
            posting.setRequiredEducation(command.requiredEducation());
        }
        if (posting.isMilitaryRequired() != command.militaryRequired()) {
            changes.add("Askerlik şartı: " + (posting.isMilitaryRequired() ? "Var" : "Yok")
                    + " → " + (command.militaryRequired() ? "Var" : "Yok"));
            posting.setMilitaryRequired(command.militaryRequired());
        }
        String skills = trimToNull(command.skills());
        if (!Objects.equals(posting.getSkills(), skills)) {
            changes.add("Aranan yetenekler güncellendi");
            posting.setSkills(skills);
        }
        if (!posting.getDescription().equals(command.description().trim())) {
            changes.add("Açıklama güncellendi");
            posting.setDescription(command.description().trim());
        }
        if (!sameMoney(posting.getSalaryMin(), command.salaryMin())
                || !sameMoney(posting.getSalaryMax(), command.salaryMax())) {
            changes.add("Maaş aralığı güncellendi");
            posting.setSalaryMin(command.salaryMin());
            posting.setSalaryMax(command.salaryMax());
        }

        if (changes.isEmpty()) {
            return posting;
        }
        jobPostingRepository.save(posting);
        auditService.recordPostingUpdated(posting, admin, String.join("; ", changes), ipAddress);
        publishPostingEvent(posting, posting.getStatus());
        log.info("Job posting updated: id={}", posting.getId());
        return posting;
    }

    @Transactional
    public void close(Long postingId, String adminUsername, String ipAddress) {
        Admin admin = findAdmin(adminUsername);
        JobPosting posting = lockPosting(postingId);
        verifyCompany(posting, admin);
        posting.close();
        jobPostingRepository.save(posting);
        auditService.recordPostingClosed(posting, admin, ipAddress);
        publishPostingEvent(posting, PostingStatus.CLOSED);
    }

    @Transactional
    public void reopen(Long postingId, String adminUsername, String ipAddress) {
        Admin admin = findAdmin(adminUsername);
        JobPosting posting = lockPosting(postingId);
        verifyCompany(posting, admin);
        posting.reopen();
        jobPostingRepository.save(posting);
        auditService.recordPostingReopened(posting, admin, ipAddress);
        publishPostingEvent(posting, PostingStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public Page<JobPostingView> findAdminPostingViews(Long companyId,
                                                      String query,
                                                      JobField field,
                                                      City city,
                                                      EmploymentType employmentType,
                                                      PostingStatus status,
                                                      Pageable pageable) {
        Specification<JobPosting> specification = JobPostingSpecifications.belongsToCompany(companyId)
                .and(JobPostingSpecifications.matches(query))
                .and(JobPostingSpecifications.hasField(field))
                .and(JobPostingSpecifications.hasCity(city))
                .and(JobPostingSpecifications.hasEmploymentType(employmentType))
                .and(JobPostingSpecifications.hasStatus(status));
        return jobPostingRepository.findAll(specification, pageable)
                .map(posting -> viewMapper.toPostingView(posting, null,
                        jobApplicationRepository.countByPostingId(posting.getId())));
    }

    @Transactional(readOnly = true)
    public JobPostingView getAdminPostingView(Long postingId) {
        JobPosting posting = jobPostingRepository.findWithCompanyById(postingId)
                .orElseThrow(() -> new ResourceNotFoundException("İlan bulunamadı: " + postingId));
        return viewMapper.toPostingView(posting, null,
                jobApplicationRepository.countByPostingId(posting.getId()));
    }

    @Transactional(readOnly = true)
    public List<JobPostingView> findLatestForAdmin(Long companyId, int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        return jobPostingRepository.findAllByCompanyId(companyId, pageable)
                .map(posting -> viewMapper.toPostingView(posting, null,
                        jobApplicationRepository.countByPostingId(posting.getId())))
                .getContent();
    }

    @Transactional(readOnly = true)
    public List<JobPostingView> findAllPostingOptions(Long companyId) {
        return jobPostingRepository.findAllByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(posting -> viewMapper.toPostingView(posting, null,
                        jobApplicationRepository.countByPostingId(posting.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<JobPostingView> findOpenPostingViews(JobSeeker seeker,
                                                     String query,
                                                     JobField field,
                                                     City city,
                                                     EmploymentType employmentType,
                                                     boolean suitableOnly,
                                                     Pageable pageable) {
        Specification<JobPosting> specification = JobPostingSpecifications.isOpen()
                .and(JobPostingSpecifications.matches(query))
                .and(JobPostingSpecifications.hasField(field))
                .and(JobPostingSpecifications.hasCity(city))
                .and(JobPostingSpecifications.hasEmploymentType(employmentType));
        if (suitableOnly) {
            specification = specification.and(JobPostingSpecifications.suitableFor(seeker));
        }
        return jobPostingRepository.findAll(specification, pageable)
                .map(posting -> {
                    MatchResult match = jobMatchService.evaluate(seeker, posting);
                    return viewMapper.toPostingView(posting, match,
                            jobApplicationRepository.countByPostingId(posting.getId()));
                });
    }

    @Transactional(readOnly = true)
    public JobPostingView getPostingForSeeker(Long postingId, JobSeeker seeker) {
        JobPosting posting = jobPostingRepository.findWithCompanyById(postingId)
                .orElseThrow(() -> new ResourceNotFoundException("İlan bulunamadı: " + postingId));
        MatchResult match = jobMatchService.evaluate(seeker, posting);
        return viewMapper.toPostingView(posting, match,
                jobApplicationRepository.countByPostingId(posting.getId()));
    }

    @Transactional(readOnly = true)
    public List<JobPostingView> findRecommendedForSeeker(JobSeeker seeker, int limit) {
        List<JobPostingView> views = jobPostingRepository
                .findByStatusOrderByCreatedAtDesc(PostingStatus.OPEN)
                .stream()
                .map(posting -> {
                    MatchResult match = jobMatchService.evaluate(seeker, posting);
                    return viewMapper.toPostingView(posting, match,
                            jobApplicationRepository.countByPostingId(posting.getId()));
                })
                .sorted(Comparator.comparing((JobPostingView view) ->
                                view.matchScore() == null ? 0 : view.matchScore()).reversed()
                        .thenComparing(JobPostingView::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(Math.max(limit, 1))
                .toList();
        return views;
    }

    @Transactional(readOnly = true)
    public List<JobPostingFileRecord> exportRecords(Long companyId) {
        return jobPostingRepository.findAllByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(viewMapper::toPostingFileRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countByCompany(Long companyId) {
        return jobPostingRepository.countByCompanyId(companyId);
    }

    @Transactional(readOnly = true)
    public long countOpenByCompany(Long companyId) {
        return jobPostingRepository.countByCompanyIdAndStatus(companyId, PostingStatus.OPEN);
    }

    private Admin findAdmin(String adminUsername) {
        return adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Şirket hesabı bulunamadı: " + adminUsername));
    }

    private JobPosting lockPosting(Long postingId) {
        return jobPostingRepository.findByIdForUpdate(postingId)
                .orElseThrow(() -> new ResourceNotFoundException("İlan bulunamadı: " + postingId));
    }

    private void verifyCompany(JobPosting posting, Admin admin) {
        if (posting.getCompany() == null || !posting.getCompany().getId().equals(admin.getId())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Bu ilan şirketinize ait değil.");
        }
    }

    private void validate(JobPostingCommand command) {
        if (command.title() == null || command.title().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "İlan başlığı zorunludur.");
        }
        if (command.field() == null || command.city() == null
                || command.employmentType() == null || command.requiredEducation() == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "Zorunlu ilan alanlarını doldurun.");
        }
        if (command.minExperienceYears() < 0 || command.minExperienceYears() > 50) {
            throw new BusinessException(ErrorCode.VALIDATION, "Minimum deneyim 0-50 arasında olmalıdır.");
        }
        if (command.description() == null || command.description().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "İlan açıklaması zorunludur.");
        }
        if (command.salaryMin() != null && command.salaryMin().signum() < 0
                || command.salaryMax() != null && command.salaryMax().signum() < 0) {
            throw new BusinessException(ErrorCode.VALIDATION, "Maaş negatif olamaz.");
        }
        if (command.salaryMin() != null && command.salaryMax() != null
                && command.salaryMin().compareTo(command.salaryMax()) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION,
                    "Minimum maaş, maksimum maaştan büyük olamaz.");
        }
    }

    private boolean sameMoney(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return left.compareTo(right) == 0;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void publishPostingEvent(JobPosting posting, PostingStatus status) {
        eventPublisher.publishEvent(new JobPostingChangedEvent(
                LocalDateTime.now(),
                posting.getId(),
                posting.getTitle(),
                posting.getCompany() != null ? posting.getCompany().getCompanyName() : "",
                posting.getField(),
                posting.getCity(),
                posting.getEmploymentType(),
                posting.getMinExperienceYears(),
                posting.getRequiredEducation(),
                posting.isMilitaryRequired(),
                status,
                posting.getSalaryMin(),
                posting.getSalaryMax()));
    }
}
