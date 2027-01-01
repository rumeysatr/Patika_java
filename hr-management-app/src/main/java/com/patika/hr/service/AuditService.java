package com.patika.hr.service;

import java.math.BigDecimal;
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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.AuditEvent;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.dto.AuditView;
import com.patika.hr.dto.LoginEventView;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.util.MaskingUtils;
import com.patika.hr.util.MoneyFormatter;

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

    public AuditEvent recordRegistration(Employee employee, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message("Yeni çalışan kaydı: " + employee.getUsername()
                        + " (" + MaskingUtils.maskEmail(employee.getEmail()) + ")")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginSuccess(Employee employee, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message("Çalışan sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginFailed(Employee employee, int attempt, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_FAILED)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message("Hatalı şifre denemesi (" + attempt + "/" + AuthService.MAX_LOGIN_ATTEMPTS + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginBlocked(Employee employee, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_BLOCKED)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message(AuthService.MAX_LOGIN_ATTEMPTS + " hatalı giriş denemesi sonrası hesap bloke edildi.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordAdminLogin(Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.ADMIN_LOGIN)
                .actorUsername(admin.getUsername())
                .message("İnsan kaynakları yöneticisi sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordEmployeeUpdated(Employee employee, Admin admin, String detail, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.EMPLOYEE_UPDATED)
                .actorUsername(admin.getUsername())
                .employee(employee)
                .message("Çalışan bilgileri güncellendi: " + detail)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordSalaryUpdated(Employee employee, Admin admin,
                                          BigDecimal previousSalary, BigDecimal newSalary, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.SALARY_UPDATED)
                .actorUsername(admin.getUsername())
                .employee(employee)
                .amount(newSalary)
                .message("Maaş güncellendi: " + MoneyFormatter.formatAmount(previousSalary)
                        + " → " + MoneyFormatter.formatAmount(newSalary) + ".")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordEmployeeUnlocked(Employee employee, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.EMPLOYEE_UNLOCKED)
                .actorUsername(admin.getUsername())
                .employee(employee)
                .message(admin.getFullName() + " hesabın blokesini kaldırdı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLeaveRequested(LeaveRequest leave, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LEAVE_REQUESTED)
                .actorUsername(leave.getEmployee().getUsername())
                .employee(leave.getEmployee())
                .referenceNo(leave.getReferenceNo())
                .message("İzin talebi: " + leave.getType().getLabel() + " ("
                        + leave.getStartDate() + " → " + leave.getEndDate() + ", "
                        + leave.getDays() + " iş günü).")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLeaveApproved(LeaveRequest leave, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LEAVE_APPROVED)
                .actorUsername(admin.getUsername())
                .employee(leave.getEmployee())
                .referenceNo(leave.getReferenceNo())
                .message("İzin onaylandı: " + leave.getEmployee().getFullName() + " ("
                        + leave.getStartDate() + " → " + leave.getEndDate() + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLeaveRejected(LeaveRequest leave, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LEAVE_REJECTED)
                .actorUsername(admin.getUsername())
                .employee(leave.getEmployee())
                .referenceNo(leave.getReferenceNo())
                .message("İzin reddedildi: " + leave.getEmployee().getFullName() + " ("
                        + leave.getStartDate() + " → " + leave.getEndDate() + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLeaveCancelled(LeaveRequest leave, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LEAVE_CANCELLED)
                .actorUsername(leave.getEmployee().getUsername())
                .employee(leave.getEmployee())
                .referenceNo(leave.getReferenceNo())
                .message("İzin talebi iptal edildi: " + leave.getType().getLabel() + " ("
                        + leave.getStartDate() + " → " + leave.getEndDate() + ").")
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
    public Page<LoginEventView> findTodayEmployeeLogins(Pageable pageable) {
        return auditEventRepository
                .findEmployeeLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView);
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findTodayEmployeeLogins(int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1));
        return auditEventRepository
                .findEmployeeLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView)
                .getContent();
    }

    @Transactional(readOnly = true)
    public long countTodayEmployeeLogins() {
        return auditEventRepository.countEmployeeLoginsInRange(
                AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow());
    }

    @Transactional(readOnly = true)
    public List<LoginEventView> findLoginHistory(Long employeeId, int limit) {
        return auditEventRepository
                .findLoginHistory(employeeId, AuditEventType.LOGIN_SUCCESS, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toLoginEventView)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countLoginHistory(Long employeeId) {
        return auditEventRepository.countByEmployeeIdAndType(employeeId, AuditEventType.LOGIN_SUCCESS);
    }

    private AuditEvent save(AuditEvent event) {
        event.setMessage(truncate(MaskingUtils.sanitizeForLog(event.getMessage()), MAX_MESSAGE_LENGTH));
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} employeeId={} amount={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getEmployee() != null ? saved.getEmployee().getId() : "-",
                saved.getAmount() != null ? saved.getAmount().toPlainString() : "-",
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
