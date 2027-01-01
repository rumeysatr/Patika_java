package com.patika.onlinecv.service;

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

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.AuditEvent;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AuditEventType;
import com.patika.onlinecv.dto.AuditView;
import com.patika.onlinecv.dto.LoginEventView;
import com.patika.onlinecv.repository.AuditEventRepository;
import com.patika.onlinecv.util.MaskingUtils;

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

    public AuditEvent recordRegistration(CvUser user, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("Yeni CV kullanıcısı kaydı: " + user.getUsername()
                        + " (" + MaskingUtils.maskEmail(user.getEmail()) + "). KVKK saklama: "
                        + user.getCvRetentionUntil() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginSuccess(CvUser user, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("Kullanıcı sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginFailed(CvUser user, int attempt, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_FAILED)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("Hatalı şifre denemesi (" + attempt + "/" + AuthService.MAX_LOGIN_ATTEMPTS + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginBlocked(CvUser user, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_BLOCKED)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message(AuthService.MAX_LOGIN_ATTEMPTS + " hatalı giriş denemesi sonrası hesap bloke edildi.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordAdminLogin(Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.ADMIN_LOGIN)
                .actorUsername(admin.getUsername())
                .message("İnsan kaynakları kullanıcısı sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordCvUpdated(CvUser user, String detail, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.CV_UPDATED)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("CV güncellendi: " + detail)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordRetentionRenewed(CvUser user, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.RETENTION_RENEWED)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("KVKK saklama süresi yenilendi: " + user.getRetentionPeriod().getLabel()
                        + ", yeni tarih " + user.getCvRetentionUntil() + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordCvDownloaded(CvUser user, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.CV_DOWNLOADED)
                .actorUsername(user.getUsername())
                .cvUser(user)
                .message("CV metin dosyası indirildi.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordUserUnlocked(CvUser user, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.USER_UNLOCKED)
                .actorUsername(admin.getUsername())
                .cvUser(user)
                .message(admin.getFullName() + " hesabın blokesini kaldırdı.")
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
    public Page<LoginEventView> findTodayUserLogins(Pageable pageable) {
        return auditEventRepository
                .findUserLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView);
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findTodayUserLogins(int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1));
        return auditEventRepository
                .findUserLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView)
                .getContent();
    }

    @Transactional(readOnly = true)
    public long countTodayUserLogins() {
        return auditEventRepository.countUserLoginsInRange(
                AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow());
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findLoginHistory(Long userId, int limit) {
        return auditEventRepository
                .findLoginHistory(userId, AuditEventType.LOGIN_SUCCESS, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toLoginEventView)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countLoginHistory(Long userId) {
        return auditEventRepository.countByCvUserIdAndType(userId, AuditEventType.LOGIN_SUCCESS);
    }

    @Transactional(readOnly = true)
    public List<AuditView> findRecentActivity(Long userId, int limit) {
        return auditEventRepository
                .findByCvUserId(userId, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toAuditView)
                .toList();
    }

    private AuditEvent save(AuditEvent event) {
        event.setMessage(truncate(MaskingUtils.sanitizeForLog(event.getMessage()), MAX_MESSAGE_LENGTH));
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} userId={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getCvUser() != null ? saved.getCvUser().getId() : "-",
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
