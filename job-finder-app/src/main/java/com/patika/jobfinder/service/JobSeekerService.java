package com.patika.jobfinder.service;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.dto.JobSeekerDetail;
import com.patika.jobfinder.dto.JobSeekerSummary;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.DuplicateResourceException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.exception.ResourceNotFoundException;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.repository.JobSeekerSpecifications;
import com.patika.jobfinder.service.command.ProfileUpdateCommand;
import com.patika.jobfinder.util.MaskingUtils;

/**
 * Job seeker profile management and the company candidate pool queries.
 */
@Service
public class JobSeekerService {

    private static final Set<ApplicationStatus> ACTIVE_APPLICATION_STATUSES =
            EnumSet.of(ApplicationStatus.PENDING, ApplicationStatus.REVIEWING);

    private final JobSeekerRepository jobSeekerRepository;
    private final AdminRepository adminRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;

    public JobSeekerService(JobSeekerRepository jobSeekerRepository,
                            AdminRepository adminRepository,
                            JobApplicationRepository jobApplicationRepository,
                            AuditService auditService,
                            ViewMapper viewMapper) {
        this.jobSeekerRepository = jobSeekerRepository;
        this.adminRepository = adminRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public JobSeeker getEntity(Long jobSeekerId) {
        return jobSeekerRepository.findById(jobSeekerId)
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + jobSeekerId));
    }

    @Transactional(readOnly = true)
    public JobSeekerDetail getProfileDetail(Long jobSeekerId) {
        JobSeeker seeker = jobSeekerRepository.findById(jobSeekerId)
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + jobSeekerId));

        long applicationCount = jobApplicationRepository.countByApplicantId(jobSeekerId);
        long activeCount = jobApplicationRepository.countByApplicantIdAndStatusIn(
                jobSeekerId, ACTIVE_APPLICATION_STATUSES);
        long acceptedCount = jobApplicationRepository.countByApplicantIdAndStatus(
                jobSeekerId, ApplicationStatus.ACCEPTED);

        return viewMapper.toSeekerDetail(seeker, applicationCount, activeCount, acceptedCount);
    }

    @Transactional
    public void updateProfile(ProfileUpdateCommand command, String ipAddress) {
        JobSeeker seeker = jobSeekerRepository.findByIdForUpdate(command.jobSeekerId())
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + command.jobSeekerId()));

        validate(command, seeker);

        List<String> changes = new ArrayList<>();
        String firstName = command.firstName().trim();
        String lastName = command.lastName().trim();
        String email = command.email().trim().toLowerCase(Locale.ROOT);
        String phone = command.phone().trim();
        String skills = trimToNull(command.skills());
        String workExperience = trimToNull(command.workExperience());
        String about = trimToNull(command.about());

        if (!seeker.getFirstName().equals(firstName)) {
            changes.add("Ad: " + seeker.getFirstName() + " → " + firstName);
            seeker.setFirstName(firstName);
        }
        if (!seeker.getLastName().equals(lastName)) {
            changes.add("Soyad: " + seeker.getLastName() + " → " + lastName);
            seeker.setLastName(lastName);
        }
        if (!seeker.getEmail().equalsIgnoreCase(email)) {
            changes.add("E-posta: " + MaskingUtils.maskEmail(seeker.getEmail())
                    + " → " + MaskingUtils.maskEmail(email));
            seeker.setEmail(email);
        }
        if (!seeker.getPhone().equals(phone)) {
            changes.add("Telefon: " + MaskingUtils.maskPhone(seeker.getPhone())
                    + " → " + MaskingUtils.maskPhone(phone));
            seeker.setPhone(phone);
        }
        if (seeker.getCity() != command.city()) {
            changes.add("Şehir: " + seeker.getCity().getLabel() + " → " + command.city().getLabel());
            seeker.setCity(command.city());
        }
        if (seeker.getField() != command.field()) {
            changes.add("Alan: " + seeker.getField().getLabel() + " → " + command.field().getLabel());
            seeker.setField(command.field());
        }
        if (seeker.getExperienceYears() != command.experienceYears()) {
            changes.add("Deneyim: " + seeker.getExperienceYears() + " yıl → " + command.experienceYears() + " yıl");
            seeker.setExperienceYears(command.experienceYears());
        }
        if (seeker.getEducationLevel() != command.educationLevel()) {
            changes.add("Eğitim: " + seeker.getEducationLevel().getLabel()
                    + " → " + command.educationLevel().getLabel());
            seeker.setEducationLevel(command.educationLevel());
        }
        if (seeker.getMilitaryStatus() != command.militaryStatus()) {
            changes.add("Askerlik: " + seeker.getMilitaryStatus().getLabel()
                    + " → " + command.militaryStatus().getLabel());
            seeker.setMilitaryStatus(command.militaryStatus());
        }
        if (!sameText(seeker.getSkills(), skills)) {
            changes.add("Yetenekler güncellendi");
            seeker.setSkills(skills);
        }
        if (!sameText(seeker.getWorkExperience(), workExperience)) {
            changes.add("İş deneyimi güncellendi");
            seeker.setWorkExperience(workExperience);
        }
        if (!sameText(seeker.getAbout(), about)) {
            changes.add("Hakkında alanı güncellendi");
            seeker.setAbout(about);
        }

        if (changes.isEmpty()) {
            return;
        }
        jobSeekerRepository.save(seeker);
        auditService.recordProfileUpdated(seeker, String.join("; ", changes), ipAddress);
    }

    @Transactional(readOnly = true)
    public Page<JobSeekerSummary> findCandidateViews(Long adminId,
                                                     String query,
                                                     JobField field,
                                                     City city,
                                                     EducationLevel educationLevel,
                                                     MilitaryStatus militaryStatus,
                                                     Integer minExperience,
                                                     AccountStatus status,
                                                     Pageable pageable) {
        Specification<JobSeeker> specification = JobSeekerSpecifications.belongsToAdmin(adminId)
                .and(JobSeekerSpecifications.matches(query))
                .and(JobSeekerSpecifications.hasField(field))
                .and(JobSeekerSpecifications.hasCity(city))
                .and(JobSeekerSpecifications.hasEducation(educationLevel))
                .and(JobSeekerSpecifications.hasMilitaryStatus(militaryStatus))
                .and(JobSeekerSpecifications.minExperience(minExperience))
                .and(JobSeekerSpecifications.hasStatus(status));
        return jobSeekerRepository.findAll(specification, pageable).map(viewMapper::toSeekerSummary);
    }

    @Transactional(readOnly = true)
    public List<JobSeekerSummary> findRecentCandidates(Long adminId, int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<JobSeeker> specification = JobSeekerSpecifications.belongsToAdmin(adminId);
        return jobSeekerRepository.findAll(specification, pageable)
                .map(viewMapper::toSeekerSummary)
                .getContent();
    }

    @Transactional
    public void unlockSeeker(Long jobSeekerId, String adminUsername, String ipAddress) {
        JobSeeker seeker = jobSeekerRepository.findByIdForUpdate(jobSeekerId)
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + jobSeekerId));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Şirket hesabı bulunamadı: " + adminUsername));

        if (seeker.getAccountStatus() == AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION, "Hesap zaten aktif.");
        }

        seeker.setAccountStatus(AccountStatus.ACTIVE);
        seeker.setFailedLoginAttempts(0);
        jobSeekerRepository.save(seeker);
        auditService.recordSeekerUnlocked(seeker, admin, ipAddress);
    }

    @Transactional(readOnly = true)
    public List<JobSeekerFileRecord> exportRecords(Long adminId) {
        return jobSeekerRepository.findAllByAdminIdOrderById(adminId)
                .stream()
                .map(viewMapper::toSeekerFileRecord)
                .toList();
    }

    private void validate(ProfileUpdateCommand command, JobSeeker seeker) {
        if (command.firstName() == null || command.firstName().isBlank()
                || command.lastName() == null || command.lastName().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "Ad ve soyad zorunludur.");
        }
        if (command.email() == null || command.email().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "E-posta zorunludur.");
        }
        if (command.phone() == null || command.phone().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "Telefon numarası zorunludur.");
        }
        if (command.city() == null || command.field() == null
                || command.educationLevel() == null || command.militaryStatus() == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "Zorunlu alanları doldurun.");
        }
        if (command.experienceYears() < 0 || command.experienceYears() > 60) {
            throw new BusinessException(ErrorCode.VALIDATION, "Deneyim yılı 0-60 arasında olmalıdır.");
        }
        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        boolean emailUsedByAnotherSeeker = jobSeekerRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(other -> !other.getId().equals(seeker.getId()))
                .isPresent();
        if (emailUsedByAnotherSeeker || adminRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }
    }

    private boolean sameText(String current, String next) {
        String left = current == null ? "" : current.trim();
        String right = next == null ? "" : next.trim();
        return left.equals(right);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
