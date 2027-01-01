package com.patika.hr.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.dto.LeaveView;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.ErrorCode;
import com.patika.hr.exception.ResourceNotFoundException;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.repository.LeaveSpecifications;
import com.patika.hr.service.command.LeaveRequestCommand;
import com.patika.hr.service.event.LeaveChangedEvent;
import com.patika.hr.service.policy.LeavePolicyFactory;
import com.patika.hr.service.policy.LeaveValidationContext;
import com.patika.hr.util.WorkingDayCounter;

/**
 * Leave workflow: employee requests, cancellation and HR approval/rejection. Leave policies
 * validate type specific limits; overlaps are checked against pending and approved requests.
 */
@Service
public class LeaveService {

    private static final Logger log = LoggerFactory.getLogger(LeaveService.class);
    private static final Set<LeaveStatus> BLOCKING_STATUSES =
            EnumSet.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final AdminRepository adminRepository;
    private final LeavePolicyFactory leavePolicyFactory;
    private final WorkingDayCounter workingDayCounter;
    private final LeaveReferenceGenerator referenceGenerator;
    private final AuditService auditService;
    private final ViewMapper viewMapper;
    private final ApplicationEventPublisher eventPublisher;

    public LeaveService(LeaveRequestRepository leaveRequestRepository,
                        EmployeeRepository employeeRepository,
                        AdminRepository adminRepository,
                        LeavePolicyFactory leavePolicyFactory,
                        WorkingDayCounter workingDayCounter,
                        LeaveReferenceGenerator referenceGenerator,
                        AuditService auditService,
                        ViewMapper viewMapper,
                        ApplicationEventPublisher eventPublisher) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
        this.adminRepository = adminRepository;
        this.leavePolicyFactory = leavePolicyFactory;
        this.workingDayCounter = workingDayCounter;
        this.referenceGenerator = referenceGenerator;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public LeaveRequest requestLeave(Long employeeId, LeaveRequestCommand command, String ipAddress) {
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışan bulunamadı: " + employeeId));

        if (employee.isBlocked()) {
            throw new BusinessException(ErrorCode.ACCOUNT_BLOCKED,
                    "Hesabınız bloke durumda. İnsan kaynakları ile iletişime geçin.");
        }
        validateDates(command);

        int workingDays = workingDayCounter.count(command.startDate(), command.endDate());
        String reason = normalizeReason(command.reason());
        leavePolicyFactory.get(command.type()).validate(new LeaveValidationContext(
                employee, command.type(), command.startDate(), command.endDate(), workingDays, reason));

        long overlapping = leaveRequestRepository.countOverlapping(
                employeeId, command.startDate(), command.endDate(), BLOCKING_STATUSES);
        if (overlapping > 0) {
            throw new BusinessException(ErrorCode.LEAVE_OVERLAP,
                    "Bu tarih aralığında bekleyen veya onaylı bir izin talebiniz bulunuyor.");
        }

        LeaveRequest leave = leaveRequestRepository.save(LeaveRequest.builder()
                .referenceNo(referenceGenerator.next())
                .employee(employee)
                .type(command.type())
                .startDate(command.startDate())
                .endDate(command.endDate())
                .days(workingDays)
                .status(LeaveStatus.PENDING)
                .reason(reason)
                .build());

        auditService.recordLeaveRequested(leave, ipAddress);
        publishLeaveEvent(leave, LeaveStatus.PENDING, ipAddress);
        log.info("Leave requested: ref={}, employee={}, days={}",
                leave.getReferenceNo(), employee.getUsername(), workingDays);
        return leave;
    }

    @Transactional
    public LeaveRequest cancelLeave(Long leaveId, Long employeeId, String ipAddress) {
        LeaveRequest leave = leaveRequestRepository.findByIdForUpdate(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("İzin talebi bulunamadı: " + leaveId));
        if (!leave.getEmployee().getId().equals(employeeId)) {
            throw new ResourceNotFoundException("İzin talebi bulunamadı: " + leaveId);
        }

        leave.cancel();
        leaveRequestRepository.save(leave);
        auditService.recordLeaveCancelled(leave, ipAddress);
        publishLeaveEvent(leave, LeaveStatus.CANCELLED, ipAddress);
        log.info("Leave cancelled: ref={}, employeeId={}", leave.getReferenceNo(), employeeId);
        return leave;
    }

    @Transactional
    public LeaveRequest approveLeave(Long leaveId, String adminUsername, String ipAddress) {
        LeaveRequest leave = lockLeave(leaveId);
        Admin admin = findAdmin(adminUsername);
        leave.approve(admin, LocalDateTime.now());
        leaveRequestRepository.save(leave);
        auditService.recordLeaveApproved(leave, admin, ipAddress);
        publishLeaveEvent(leave, LeaveStatus.APPROVED, ipAddress);
        log.info("Leave approved: ref={}, admin={}", leave.getReferenceNo(), adminUsername);
        return leave;
    }

    @Transactional
    public LeaveRequest rejectLeave(Long leaveId, String adminUsername, String ipAddress) {
        LeaveRequest leave = lockLeave(leaveId);
        Admin admin = findAdmin(adminUsername);
        leave.reject(admin, LocalDateTime.now());
        leaveRequestRepository.save(leave);
        auditService.recordLeaveRejected(leave, admin, ipAddress);
        publishLeaveEvent(leave, LeaveStatus.REJECTED, ipAddress);
        log.info("Leave rejected: ref={}, admin={}", leave.getReferenceNo(), adminUsername);
        return leave;
    }

    @Transactional(readOnly = true)
    public Page<LeaveView> findLeavesForAdmin(Long adminId, LeaveStatus status, LeaveType type, Pageable pageable) {
        Specification<LeaveRequest> specification = LeaveSpecifications.belongsToAdmin(adminId)
                .and(LeaveSpecifications.hasStatus(status))
                .and(LeaveSpecifications.hasType(type));
        return leaveRequestRepository.findAll(specification, pageable).map(viewMapper::toLeaveView);
    }

    @Transactional(readOnly = true)
    public Page<LeaveView> findTodayLeaves(Long adminId, LocalDate date, Pageable pageable) {
        Specification<LeaveRequest> specification = LeaveSpecifications.belongsToAdmin(adminId)
                .and(LeaveSpecifications.approvedOn(date));
        return leaveRequestRepository.findAll(specification, pageable).map(viewMapper::toLeaveView);
    }

    @Transactional(readOnly = true)
    public List<LeaveView> findTodayLeavesList(Long adminId, LocalDate date) {
        return leaveRequestRepository.findApprovedOnDate(adminId, date, LeaveStatus.APPROVED)
                .stream()
                .map(viewMapper::toLeaveView)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<LeaveView> findLeavesForEmployee(Long employeeId, LeaveStatus status, Pageable pageable) {
        Page<LeaveRequest> page = (status == null)
                ? leaveRequestRepository.findByEmployeeId(employeeId, pageable)
                : leaveRequestRepository.findByEmployeeIdAndStatus(employeeId, status, pageable);
        return page.map(viewMapper::toLeaveView);
    }

    @Transactional(readOnly = true)
    public List<LeaveView> recentForEmployee(Long employeeId, int limit) {
        return leaveRequestRepository
                .findRecentByEmployeeId(employeeId, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toLeaveView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveView> recentForAdmin(Long adminId, int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<LeaveRequest> specification = LeaveSpecifications.belongsToAdmin(adminId);
        return leaveRequestRepository.findAll(specification, pageable)
                .map(viewMapper::toLeaveView)
                .getContent();
    }

    @Transactional(readOnly = true)
    public long countPendingForAdmin(Long adminId) {
        Specification<LeaveRequest> specification = LeaveSpecifications.belongsToAdmin(adminId)
                .and(LeaveSpecifications.hasStatus(LeaveStatus.PENDING));
        return leaveRequestRepository.count(specification);
    }

    @Transactional(readOnly = true)
    public long countPendingForEmployee(Long employeeId) {
        return leaveRequestRepository.countByEmployeeIdAndStatus(employeeId, LeaveStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long countTotalForEmployee(Long employeeId) {
        return leaveRequestRepository.countByEmployeeId(employeeId);
    }

    @Transactional(readOnly = true)
    public long approvedDaysThisYear(Long employeeId) {
        int currentYear = LocalDate.now().getYear();
        LocalDate yearStart = LocalDate.of(currentYear, 1, 1);
        LocalDate yearEnd = LocalDate.of(currentYear, 12, 31);
        return leaveRequestRepository.findByEmployeeIdAndStatus(employeeId, LeaveStatus.APPROVED)
                .stream()
                .filter(leave -> !leave.getEndDate().isBefore(yearStart)
                        && !leave.getStartDate().isAfter(yearEnd))
                .mapToLong(leave -> workingDayCounter.count(
                        leave.getStartDate().isBefore(yearStart) ? yearStart : leave.getStartDate(),
                        leave.getEndDate().isAfter(yearEnd) ? yearEnd : leave.getEndDate()))
                .sum();
    }

    @Transactional(readOnly = true)
    public List<LeaveFileRecord> exportRecords(Long adminId) {
        return leaveRequestRepository.findAllByAdminIdOrderByCreatedAtDesc(adminId)
                .stream()
                .map(viewMapper::toLeaveFileRecord)
                .toList();
    }

    private LeaveRequest lockLeave(Long leaveId) {
        return leaveRequestRepository.findByIdForUpdate(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("İzin talebi bulunamadı: " + leaveId));
    }

    private Admin findAdmin(String adminUsername) {
        return adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Yönetici bulunamadı: " + adminUsername));
    }

    private void validateDates(LeaveRequestCommand command) {
        if (command.type() == null || command.startDate() == null || command.endDate() == null) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE, "İzin türü ve tarih aralığı zorunludur.");
        }
        if (command.startDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE,
                    "İzin başlangıç tarihi bugün veya ileri bir tarih olmalıdır.");
        }
        if (command.endDate().isBefore(command.startDate())) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE,
                    "İzin bitiş tarihi başlangıç tarihinden önce olamaz.");
        }
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String trimmed = reason.trim();
        return trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed;
    }

    private void publishLeaveEvent(LeaveRequest leave, LeaveStatus status, String ipAddress) {
        eventPublisher.publishEvent(new LeaveChangedEvent(
                LocalDateTime.now(),
                leave.getReferenceNo(),
                leave.getEmployee().getUsername(),
                leave.getType(),
                leave.getStartDate(),
                leave.getEndDate(),
                leave.getDays(),
                status,
                leave.getReason()));
    }
}
