package com.patika.hr.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.EmployeeSummary;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.DuplicateResourceException;
import com.patika.hr.exception.ErrorCode;
import com.patika.hr.exception.ResourceNotFoundException;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.EmployeeSpecifications;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.service.command.EmployeeUpdateCommand;
import com.patika.hr.util.MaskingUtils;
import com.patika.hr.util.WorkingDayCounter;

/**
 * HR-facing employee queries and account administration.
 */
@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final AdminRepository adminRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;
    private final WorkingDayCounter workingDayCounter;

    public EmployeeService(EmployeeRepository employeeRepository,
                           AdminRepository adminRepository,
                           LeaveRequestRepository leaveRequestRepository,
                           AuditService auditService,
                           ViewMapper viewMapper,
                           WorkingDayCounter workingDayCounter) {
        this.employeeRepository = employeeRepository;
        this.adminRepository = adminRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
        this.workingDayCounter = workingDayCounter;
    }

    @Transactional(readOnly = true)
    public EmployeeDetail getEmployeeDetail(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışan bulunamadı: " + employeeId));

        long pendingLeaveCount = leaveRequestRepository.countByEmployeeIdAndStatus(employeeId, LeaveStatus.PENDING);
        long totalLeaveCount = leaveRequestRepository.countByEmployeeId(employeeId);
        long approvedDaysThisYear = approvedDaysThisYear(employeeId);

        return viewMapper.toEmployeeDetail(
                employee,
                pendingLeaveCount,
                approvedDaysThisYear,
                totalLeaveCount,
                viewMapper.yearsOfService(employee.getHireDate()));
    }

    @Transactional(readOnly = true)
    public Page<EmployeeSummary> findEmployeeViews(Long adminId,
                                                   String query,
                                                   Department department,
                                                   AccountStatus status,
                                                   Pageable pageable) {
        Specification<Employee> specification = EmployeeSpecifications.belongsToAdmin(adminId)
                .and(EmployeeSpecifications.matches(query))
                .and(EmployeeSpecifications.hasDepartment(department))
                .and(EmployeeSpecifications.hasStatus(status));
        return employeeRepository.findAll(specification, pageable).map(viewMapper::toEmployeeSummary);
    }

    @Transactional
    public void updateEmployee(EmployeeUpdateCommand command, String adminUsername, String ipAddress) {
        Employee employee = employeeRepository.findByIdForUpdate(command.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Çalışan bulunamadı: " + command.employeeId()));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Yönetici bulunamadı: " + adminUsername));

        validateUpdate(command, employee);

        String newEmail = command.email().trim().toLowerCase(Locale.ROOT);
        String newFullName = command.fullName().trim();
        String newPosition = command.position().trim();
        BigDecimal newSalary = command.salary().setScale(2, RoundingMode.HALF_UP);

        List<String> changes = new ArrayList<>();
        BigDecimal previousSalary = employee.getSalary();

        if (!employee.getFullName().equals(newFullName)) {
            changes.add("Ad soyad: " + employee.getFullName() + " → " + newFullName);
            employee.setFullName(newFullName);
        }
        if (!employee.getEmail().equalsIgnoreCase(newEmail)) {
            changes.add("E-posta: " + MaskingUtils.maskEmail(employee.getEmail())
                    + " → " + MaskingUtils.maskEmail(newEmail));
            employee.setEmail(newEmail);
        }
        if (employee.getDepartment() != command.department()) {
            changes.add("Departman: " + employee.getDepartment().getLabel()
                    + " → " + command.department().getLabel());
            employee.setDepartment(command.department());
        }
        if (!employee.getPosition().equals(newPosition)) {
            changes.add("Pozisyon: " + employee.getPosition() + " → " + newPosition);
            employee.setPosition(newPosition);
        }
        if (employee.getEmploymentType() != command.employmentType()) {
            changes.add("Çalışma türü: " + employee.getEmploymentType().getLabel()
                    + " → " + command.employmentType().getLabel());
            employee.setEmploymentType(command.employmentType());
        }
        if (!employee.getHireDate().equals(command.hireDate())) {
            changes.add("İşe giriş: " + employee.getHireDate() + " → " + command.hireDate());
            employee.setHireDate(command.hireDate());
        }

        boolean salaryChanged = previousSalary.compareTo(newSalary) != 0;
        if (salaryChanged) {
            employee.setSalary(newSalary);
        }

        if (!salaryChanged && changes.isEmpty()) {
            return;
        }

        employeeRepository.save(employee);

        if (salaryChanged) {
            auditService.recordSalaryUpdated(employee, admin, previousSalary, newSalary, ipAddress);
        }
        if (!changes.isEmpty()) {
            auditService.recordEmployeeUpdated(employee, admin, String.join("; ", changes), ipAddress);
        }
    }

    @Transactional
    public void unlockEmployee(Long employeeId, String adminUsername, String ipAddress) {
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışan bulunamadı: " + employeeId));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Yönetici bulunamadı: " + adminUsername));

        if (employee.getAccountStatus() == AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION, "Hesap zaten aktif.");
        }

        employee.setAccountStatus(AccountStatus.ACTIVE);
        employee.setFailedLoginAttempts(0);
        employeeRepository.save(employee);
        auditService.recordEmployeeUnlocked(employee, admin, ipAddress);
    }

    @Transactional(readOnly = true)
    public List<EmployeeFileRecord> exportRecords(Long adminId) {
        return employeeRepository.findAllByAdminIdOrderById(adminId)
                .stream()
                .map(viewMapper::toEmployeeFileRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummary> findPayrollEmployees(Long adminId) {
        return employeeRepository.findAllByAdminIdOrderBySalaryDesc(adminId)
                .stream()
                .map(viewMapper::toEmployeeSummary)
                .toList();
    }

    private long approvedDaysThisYear(Long employeeId) {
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

    private void validateUpdate(EmployeeUpdateCommand command, Employee employee) {
        if (command.fullName() == null || command.fullName().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "Ad soyad zorunludur.");
        }
        if (command.email() == null || command.email().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "E-posta zorunludur.");
        }
        String newEmail = command.email().trim().toLowerCase(Locale.ROOT);
        boolean emailUsedByAnotherEmployee = employeeRepository.findByEmailIgnoreCase(newEmail)
                .filter(other -> !other.getId().equals(employee.getId()))
                .isPresent();
        if (emailUsedByAnotherEmployee || adminRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }
        if (command.department() == null || command.employmentType() == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "Departman ve çalışma türü zorunludur.");
        }
        if (command.position() == null || command.position().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION, "Pozisyon zorunludur.");
        }
        if (command.salary() == null || command.salary().signum() < 0) {
            throw new BusinessException(ErrorCode.VALIDATION, "Maaş negatif olamaz.");
        }
        if (command.hireDate() == null || command.hireDate().isAfter(LocalDate.now())) {
            throw new BusinessException(ErrorCode.VALIDATION, "İşe giriş tarihi gelecekte olamaz.");
        }
    }
}
