package com.patika.onlinecv.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.dto.CvUserDetail;
import com.patika.onlinecv.dto.CvUserSummary;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.exception.DuplicateResourceException;
import com.patika.onlinecv.exception.ErrorCode;
import com.patika.onlinecv.exception.ResourceNotFoundException;
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.repository.CvUserSpecifications;
import com.patika.onlinecv.service.command.ProfileUpdateCommand;
import com.patika.onlinecv.service.command.RetentionRenewCommand;
import com.patika.onlinecv.util.MaskingUtils;

/**
 * User CV profile management, KVKK retention renewal and the HR CV pool queries.
 */
@Service
public class CvUserService {

    private final CvUserRepository cvUserRepository;
    private final AdminRepository adminRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;
    private final CvScoreService cvScoreService;

    public CvUserService(CvUserRepository cvUserRepository,
                         AdminRepository adminRepository,
                         AuditService auditService,
                         ViewMapper viewMapper,
                         CvScoreService cvScoreService) {
        this.cvUserRepository = cvUserRepository;
        this.adminRepository = adminRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
        this.cvScoreService = cvScoreService;
    }

    @Transactional(readOnly = true)
    public CvUser getEntity(Long userId) {
        return cvUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + userId));
    }

    @Transactional(readOnly = true)
    public CvUserDetail getProfileDetail(Long userId) {
        CvUser user = cvUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + userId));
        return viewMapper.toUserDetail(user, cvScoreService.evaluate(user));
    }

    @Transactional
    public void updateProfile(ProfileUpdateCommand command, String ipAddress) {
        CvUser user = cvUserRepository.findByIdForUpdate(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + command.userId()));

        validate(command, user);

        List<String> changes = new ArrayList<>();
        String firstName = command.firstName().trim();
        String lastName = command.lastName().trim();
        String email = command.email().trim().toLowerCase(Locale.ROOT);
        String phone = command.phone().trim();
        String headline = trimToNull(command.headline());
        String schoolName = trimToNull(command.schoolName());
        String departmentName = trimToNull(command.departmentName());
        String skills = trimToNull(command.skills());
        String languages = trimToNull(command.languages());
        String certificates = trimToNull(command.certificates());
        String workExperience = trimToNull(command.workExperience());
        String summary = trimToNull(command.summary());

        if (!user.getFirstName().equals(firstName)) {
            changes.add("Ad: " + user.getFirstName() + " → " + firstName);
            user.setFirstName(firstName);
        }
        if (!user.getLastName().equals(lastName)) {
            changes.add("Soyad: " + user.getLastName() + " → " + lastName);
            user.setLastName(lastName);
        }
        if (!user.getEmail().equalsIgnoreCase(email)) {
            changes.add("E-posta: " + MaskingUtils.maskEmail(user.getEmail())
                    + " → " + MaskingUtils.maskEmail(email));
            user.setEmail(email);
        }
        if (!user.getPhone().equals(phone)) {
            changes.add("Telefon: " + MaskingUtils.maskPhone(user.getPhone())
                    + " → " + MaskingUtils.maskPhone(phone));
            user.setPhone(phone);
        }
        if (user.getCity() != command.city()) {
            changes.add("Şehir: " + user.getCity().getLabel() + " → " + command.city().getLabel());
            user.setCity(command.city());
        }
        if (user.getField() != command.field()) {
            changes.add("Alan: " + user.getField().getLabel() + " → " + command.field().getLabel());
            user.setField(command.field());
        }
        if (!sameText(user.getHeadline(), headline)) {
            changes.add("Kariyer başlığı güncellendi");
            user.setHeadline(headline);
        }
        if (user.getExperienceYears() != command.experienceYears()) {
            changes.add("Deneyim: " + user.getExperienceYears() + " yıl → " + command.experienceYears() + " yıl");
            user.setExperienceYears(command.experienceYears());
        }
        if (user.getEducationLevel() != command.educationLevel()) {
            changes.add("Eğitim: " + user.getEducationLevel().getLabel()
                    + " → " + command.educationLevel().getLabel());
            user.setEducationLevel(command.educationLevel());
        }
        if (!sameText(user.getSchoolName(), schoolName)) {
            changes.add("Okul bilgisi güncellendi");
            user.setSchoolName(schoolName);
        }
        if (!sameText(user.getDepartmentName(), departmentName)) {
            changes.add("Bölüm bilgisi güncellendi");
            user.setDepartmentName(departmentName);
        }
        if (!java.util.Objects.equals(user.getGraduationYear(), command.graduationYear())) {
            changes.add("Mezuniyet yılı güncellendi");
            user.setGraduationYear(command.graduationYear());
        }
        if (user.getMilitaryStatus() != command.militaryStatus()) {
            changes.add("Askerlik: " + user.getMilitaryStatus().getLabel()
                    + " → " + command.militaryStatus().getLabel());
            user.setMilitaryStatus(command.militaryStatus());
        }
        if (!sameText(user.getSkills(), skills)) {
            changes.add("Yetenekler güncellendi");
            user.setSkills(skills);
        }
        if (!sameText(user.getLanguages(), languages)) {
            changes.add("Yabancı diller güncellendi");
            user.setLanguages(languages);
        }
        if (!sameText(user.getCertificates(), certificates)) {
            changes.add("Sertifikalar güncellendi");
            user.setCertificates(certificates);
        }
        if (!sameText(user.getWorkExperience(), workExperience)) {
            changes.add("İş deneyimi güncellendi");
            user.setWorkExperience(workExperience);
        }
        if (!sameText(user.getSummary(), summary)) {
            changes.add("CV özeti güncellendi");
            user.setSummary(summary);
        }
        if (user.getRetentionPeriod() != command.retentionPeriod()) {
            user.setRetentionPeriod(command.retentionPeriod());
            user.setCvRetentionUntil(command.retentionPeriod().calculateUntil(LocalDate.now()));
            changes.add("KVKK saklama süresi: " + command.retentionPeriod().getLabel()
                    + " (yeni tarih " + user.getCvRetentionUntil() + ")");
        }

        if (changes.isEmpty()) {
            return;
        }
        user.setCvUpdatedAt(java.time.LocalDateTime.now());
        cvUserRepository.save(user);
        auditService.recordCvUpdated(user, String.join("; ", changes), ipAddress);
    }

    @Transactional
    public void renewRetention(RetentionRenewCommand command, String ipAddress) {
        CvUser user = cvUserRepository.findByIdForUpdate(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + command.userId()));
        if (command.retentionPeriod() == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "Yeni saklama süresi zorunludur.");
        }
        user.setRetentionPeriod(command.retentionPeriod());
        user.setCvRetentionUntil(command.retentionPeriod().calculateUntil(LocalDate.now()));
        user.setCvUpdatedAt(java.time.LocalDateTime.now());
        cvUserRepository.save(user);
        auditService.recordRetentionRenewed(user, ipAddress);
    }

    @Transactional(readOnly = true)
    public Page<CvUserSummary> findCandidateViews(Long adminId,
                                                  String query,
                                                  JobField field,
                                                  City city,
                                                  EducationLevel educationLevel,
                                                  MilitaryStatus militaryStatus,
                                                  Integer minExperience,
                                                  RetentionStatus retentionStatus,
                                                  AccountStatus status,
                                                  Pageable pageable) {
        Specification<CvUser> specification = CvUserSpecifications.belongsToAdmin(adminId)
                .and(CvUserSpecifications.matches(query))
                .and(CvUserSpecifications.hasField(field))
                .and(CvUserSpecifications.hasCity(city))
                .and(CvUserSpecifications.hasEducation(educationLevel))
                .and(CvUserSpecifications.hasMilitaryStatus(militaryStatus))
                .and(CvUserSpecifications.minExperience(minExperience))
                .and(CvUserSpecifications.hasRetentionStatus(retentionStatus))
                .and(CvUserSpecifications.hasStatus(status));
        return cvUserRepository.findAll(specification, pageable).map(viewMapper::toUserSummary);
    }

    @Transactional(readOnly = true)
    public List<CvUserSummary> findRecentCandidates(Long adminId, int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<CvUser> specification = CvUserSpecifications.belongsToAdmin(adminId);
        return cvUserRepository.findAll(specification, pageable)
                .map(viewMapper::toUserSummary)
                .getContent();
    }

    @Transactional
    public void unlockUser(Long userId, String adminUsername, String ipAddress) {
        CvUser user = cvUserRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + userId));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("İK hesabı bulunamadı: " + adminUsername));

        if (user.getAccountStatus() == AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION, "Hesap zaten aktif.");
        }

        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        cvUserRepository.save(user);
        auditService.recordUserUnlocked(user, admin, ipAddress);
    }

    @Transactional(readOnly = true)
    public List<CvUserFileRecord> exportRecords(Long adminId) {
        return cvUserRepository.findAllByAdminIdOrderById(adminId)
                .stream()
                .map(viewMapper::toFileRecord)
                .toList();
    }

    private void validate(ProfileUpdateCommand command, CvUser user) {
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
                || command.educationLevel() == null || command.militaryStatus() == null
                || command.retentionPeriod() == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "Zorunlu alanları doldurun.");
        }
        if (command.experienceYears() < 0 || command.experienceYears() > 60) {
            throw new BusinessException(ErrorCode.VALIDATION, "Deneyim yılı 0-60 arasında olmalıdır.");
        }
        if (command.graduationYear() != null
                && (command.graduationYear() < 1940 || command.graduationYear() > 2100)) {
            throw new BusinessException(ErrorCode.VALIDATION, "Mezuniyet yılı 1940-2100 arasında olmalıdır.");
        }
        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        boolean emailUsedByAnotherUser = cvUserRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(other -> !other.getId().equals(user.getId()))
                .isPresent();
        if (emailUsedByAnotherUser || adminRepository.existsByEmailIgnoreCase(normalizedEmail)) {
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
