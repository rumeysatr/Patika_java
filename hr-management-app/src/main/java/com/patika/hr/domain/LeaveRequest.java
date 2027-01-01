package com.patika.hr.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Leave request made by an employee and reviewed by the HR admin.
 */
@Entity
@Table(name = "leave_requests", indexes = {
        @Index(name = "idx_leaves_employee", columnList = "employee_id"),
        @Index(name = "idx_leaves_status", columnList = "status"),
        @Index(name = "idx_leaves_dates", columnList = "start_date, end_date")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class LeaveRequest extends BaseEntity {

    @Column(name = "reference_no", nullable = false, unique = true, length = 40)
    private String referenceNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveType type;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    private int days;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status = LeaveStatus.PENDING;

    @Column(length = 500)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private Admin reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    public void approve(Admin admin, LocalDateTime when) {
        transitionTo(LeaveStatus.APPROVED, admin, when);
    }

    public void reject(Admin admin, LocalDateTime when) {
        transitionTo(LeaveStatus.REJECTED, admin, when);
    }

    public void cancel() {
        if (!status.canTransitionTo(LeaveStatus.CANCELLED)) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE_STATE,
                    "İzin talebi " + status.getLabel().toLowerCase() + " durumunda olduğu için iptal edilemez.");
        }
        this.status = LeaveStatus.CANCELLED;
    }

    private void transitionTo(LeaveStatus target, Admin admin, LocalDateTime when) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE_STATE,
                    "İzin talebi " + status.getLabel().toLowerCase() + " durumunda olduğu için bu işlem yapılamaz.");
        }
        this.status = target;
        this.reviewedBy = admin;
        this.reviewedAt = when;
    }

    public boolean coversDate(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
