package com.patika.jobfinder.domain;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Application of a job seeker to a job posting. One application per seeker and posting.
 */
@Entity
@Table(name = "job_applications",
        uniqueConstraints = @UniqueConstraint(name = "uk_application_posting_seeker",
                columnNames = {"posting_id", "applicant_id"}),
        indexes = {
                @Index(name = "idx_applications_posting", columnList = "posting_id"),
                @Index(name = "idx_applications_applicant", columnList = "applicant_id"),
                @Index(name = "idx_applications_status", columnList = "status")
        })
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class JobApplication extends BaseEntity {

    @Column(name = "reference_no", nullable = false, unique = true, length = 40)
    private String referenceNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "posting_id", nullable = false)
    private JobPosting posting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id", nullable = false)
    private JobSeeker applicant;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @Column(name = "cover_letter", length = 1000)
    private String coverLetter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private Admin reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public void withdraw() {
        if (!status.canTransitionTo(ApplicationStatus.WITHDRAWN)) {
            throw new BusinessException(ErrorCode.INVALID_APPLICATION_STATE,
                    "Başvuru " + status.getLabel().toLowerCase() + " durumunda olduğu için geri çekilemez.");
        }
        this.status = ApplicationStatus.WITHDRAWN;
        this.updatedAt = LocalDateTime.now();
    }

    public void changeStatus(ApplicationStatus target, Admin reviewer, LocalDateTime when) {
        if (target == null) {
            throw new BusinessException(ErrorCode.INVALID_APPLICATION_STATE, "Yeni başvuru durumu zorunludur.");
        }
        if (target == ApplicationStatus.WITHDRAWN) {
            throw new BusinessException(ErrorCode.INVALID_APPLICATION_STATE,
                    "Geri çekme işlemi yalnızca başvuru sahibi tarafından yapılabilir.");
        }
        if (!status.canTransitionTo(target)) {
            throw new BusinessException(ErrorCode.INVALID_APPLICATION_STATE,
                    "Başvuru " + status.getLabel().toLowerCase() + " durumunda olduğu için bu duruma geçirilemez.");
        }
        this.status = target;
        this.reviewedBy = reviewer;
        this.reviewedAt = when;
        this.updatedAt = when;
    }

    @PreUpdate
    protected void onUpdate() {
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }
}
