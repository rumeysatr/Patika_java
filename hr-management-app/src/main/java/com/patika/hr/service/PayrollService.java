package com.patika.hr.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.dto.DepartmentPayroll;
import com.patika.hr.dto.EmployeeSummary;
import com.patika.hr.dto.PayrollSummary;
import com.patika.hr.repository.EmployeeRepository;

/**
 * Monthly payroll reporting. Department totals and averages are calculated with the
 * Stream API and grouped into an EnumMap keyed by department.
 */
@Service
public class PayrollService {

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    private final EmployeeRepository employeeRepository;
    private final ViewMapper viewMapper;

    public PayrollService(EmployeeRepository employeeRepository, ViewMapper viewMapper) {
        this.employeeRepository = employeeRepository;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public PayrollSummary summary(Long adminId) {
        List<Employee> employees = employeeRepository.findAllByAdminIdOrderBySalaryDesc(adminId);
        long count = employees.size();

        BigDecimal total = employees.stream()
                .map(Employee::getSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal average = count == 0
                ? BigDecimal.ZERO.setScale(2)
                : total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);

        BigDecimal min = employees.stream()
                .map(Employee::getSalary)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        BigDecimal max = employees.stream()
                .map(Employee::getSalary)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        BigDecimal annual = total.multiply(MONTHS_PER_YEAR).setScale(2, RoundingMode.HALF_UP);

        Map<Department, List<Employee>> grouped = employees.stream()
                .collect(Collectors.groupingBy(
                        Employee::getDepartment,
                        () -> new EnumMap<>(Department.class),
                        Collectors.toList()));

        List<DepartmentPayroll> departments = grouped.entrySet().stream()
                .map(entry -> {
                    List<Employee> members = entry.getValue();
                    BigDecimal departmentTotal = members.stream()
                            .map(Employee::getSalary)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal departmentAverage = departmentTotal.divide(
                            BigDecimal.valueOf(members.size()), 2, RoundingMode.HALF_UP);
                    int share = total.signum() == 0
                            ? 0
                            : departmentTotal.multiply(BigDecimal.valueOf(100))
                                    .divide(total, 0, RoundingMode.HALF_UP)
                                    .intValue();
                    return new DepartmentPayroll(
                            entry.getKey(),
                            entry.getKey().getLabel(),
                            members.size(),
                            departmentTotal.setScale(2, RoundingMode.HALF_UP),
                            departmentAverage,
                            share);
                })
                .sorted(Comparator.comparing(DepartmentPayroll::totalSalary).reversed())
                .toList();

        List<EmployeeSummary> topEarners = employees.stream()
                .limit(5)
                .map(viewMapper::toEmployeeSummary)
                .toList();

        return new PayrollSummary(count, total, average, min, max, annual, departments, topEarners);
    }
}
