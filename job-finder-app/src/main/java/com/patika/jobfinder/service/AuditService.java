package com.patika.jobfinder.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.AuditEvent;
import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.dto.AuditView;
import com.patika.jobfinder.dto.LoginEventView;
import com.patika.jobfinder.repository.AuditEventRepository;
import com.patika.jobfinder.util.MaskingUtils;

/**
 * Persists the database audit trail and writes one structured line per event to the
 * dedicated {@code AUDIT} logger (logs/audit.log).
 */
@Service
@Transactional
public class AuditService {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final AuditEventRepository auditEventRepository;
    private final ViewMapper viewMapper;

    public AuditService(AuditEventRepository auditEventRepository, ViewMapper viewMapper) {
        this.auditEventRepository = auditEventRepository;
        this.viewMapper = viewMapper;
    }

    public AuditEvent recordRegistration(JobSeeker seeker, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("Yeni iş arayan kaydı: " + seeker.getUsername()
                        + " (" + MaskingUtils.maskEmail(seeker.getEmail()) + ")")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginSuccess(JobSeeker seeker, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("İş arayan sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginFailed(JobSeeker seeker, int attempt, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_FAILED)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("Hatalı şifre denemesi (" + attempt + "/" + AuthService.MAX_LOGIN_ATTEMPTS + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginBlocked(JobSeeker seeker, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_BLOCKED)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message(AuthService.MAX_LOGIN_ATTEMPTS + " hatalı giriş denemesi sonrası hesap bloke edildi.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordAdminLogin(Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.ADMIN_LOGIN)
                .actorUsername(admin.getUsername())
                .message("Şirket hesabı sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordProfileUpdated(JobSeeker seeker, String detail, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.PROFILE_UPDATED)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .message("Profil güncellendi: " + detail)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordSeekerUnlocked(JobSeeker seeker, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.JOB_SEEKER_UNLOCKED)
                .actorUsername(admin.getUsername())
                .jobSeeker(seeker)
                .message(admin.getFullName() + " hesabın blokesini kaldırdı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordPostingCreated(JobPosting posting, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.POSTING_CREATED)
                .actorUsername(admin.getUsername())
                .message("Yeni ilan yayınlandı: " + posting.getTitle() + " ("
                        + posting.getField().getLabel() + " · " + posting.getCity().getLabel() + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordPostingUpdated(JobPosting posting, Admin admin, String detail, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.POSTING_UPDATED)
                .actorUsername(admin.getUsername())
                .message("İlan güncellendi: " + posting.getTitle() + ". " + detail)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordPostingClosed(JobPosting posting, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.POSTING_CLOSED)
                .actorUsername(admin.getUsername())
                .message("İlan kapatıldı: " + posting.getTitle() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordPostingReopened(JobPosting posting, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.POSTING_REOPENED)
                .actorUsername(admin.getUsername())
                .message("İlan yeniden açıldı: " + posting.getTitle() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordApplicationSubmitted(JobApplication application, String ipAddress) {
        JobSeeker seeker = application.getApplicant();
        return save(AuditEvent.builder()
                .type(AuditEventType.APPLICATION_SUBMITTED)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .referenceNo(application.getReferenceNo())
                .message("Başvuru yapıldı: " + application.getPosting().getTitle() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordApplicationStatusChanged(JobApplication application, ApplicationStatus previous,
                                                     Admin admin, String ipAddress) {
        JobSeeker seeker = application.getApplicant();
        return save(AuditEvent.builder()
                .type(AuditEventType.APPLICATION_STATUS_CHANGED)
                .actorUsername(admin.getUsername())
                .jobSeeker(seeker)
                .referenceNo(application.getReferenceNo())
                .message("Başvuru durumu güncellendi: " + previous.getLabel() + " → "
                        + application.getStatus().getLabel() + " (" + application.getPosting().getTitle() + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordApplicationWithdrawn(JobApplication application, String ipAddress) {
        JobSeeker seeker = application.getApplicant();
        return save(AuditEvent.builder()
                .type(AuditEventType.APPLICATION_WITHDRAWN)
                .actorUsername(seeker.getUsername())
                .jobSeeker(seeker)
                .referenceNo(application.getReferenceNo())
                .message("Başvuru geri çekildi: " + application.getPosting().getTitle() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordExport(String adminUsername, String fileName, int rowCount, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.EXPORT)
                .actorUsername(adminUsername)
                .message("CSV dışa aktarıldı: " + fileName + " (" + rowCount + " kayıt).")
                .ipAddress(ipAddress)
                .build());
    }

    @Transactional(readOnly = true)
    public Page<AuditView> findAudits(AuditEventType type, Pageable pageable) {
        Page<AuditEvent> page = type == null
                ? auditEventRepository.findAllNewest(pageable)
                : auditEventRepository.findByTypeNewest(type, pageable);
        return page.map(viewMapper::toAuditView);
    }

    @Transactional(readOnly = true)
    public Page<LoginEventView> findTodaySeekerLogins(Pageable pageable) {
        return auditEventRepository
                .findSeekerLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView);
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findTodaySeekerLogins(int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1));
        return auditEventRepository
                .findSeekerLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView)
                .getContent();
    }

    @Transactional(readOnly = true)
    public long countTodaySeekerLogins() {
        return auditEventRepository.countSeekerLoginsInRange(
                AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow());
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findLoginHistory(Long jobSeekerId, int limit) {
        return auditEventRepository
                .findLoginHistory(jobSeekerId, AuditEventType.LOGIN_SUCCESS, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toLoginEventView)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countLoginHistory(Long jobSeekerId) {
        return auditEventRepository.countByJobSeekerIdAndType(jobSeekerId, AuditEventType.LOGIN_SUCCESS);
    }

    private AuditEvent save(AuditEvent event) {
        event.setMessage(truncate(MaskingUtils.sanitizeForLog(event.getMessage()), MAX_MESSAGE_LENGTH));
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} jobSeekerId={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getJobSeeker() != null ? saved.getJobSeeker().getId() : "-",
                saved.getReferenceNo() != null ? saved.getReferenceNo() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
        return saved;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private LocalDateTime startOfToday() {
        return LocalDate.now().atStartOfDay();
    }

    private LocalDateTime startOfTomorrow() {
        return startOfToday().plusDays(1);
    }
}
