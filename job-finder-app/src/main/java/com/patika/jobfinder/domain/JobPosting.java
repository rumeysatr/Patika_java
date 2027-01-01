package com.patika.jobfinder.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Job posting published by a company. Contains the requirements job seekers filter and match on.
 */
@Entity
@Table(name = "job_postings", indexes = {
        @Index(name = "idx_postings_company", columnList = "company_id"),
        @Index(name = "idx_postings_status", columnList = "status"),
        @Index(name = "idx_postings_field", columnList = "field"),
        @Index(name = "idx_postings_city", columnList = "city")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class JobPosting extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Admin company;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private JobField field;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private City city;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Builder.Default
    @Column(name = "min_experience_years", nullable = false)
    private int minExperienceYears = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_education", nullable = false, length = 20)
    private EducationLevel requiredEducation;

    @Builder.Default
    @Column(name = "military_required", nullable = false)
    private boolean militaryRequired = false;

    @Column(length = 500)
    private String skills;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "salary_min", precision = 19, scale = 2)
    private BigDecimal salaryMin;

    @Column(name = "salary_max", precision = 19, scale = 2)
    private BigDecimal salaryMax;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PostingStatus status = PostingStatus.OPEN;

    @Builder.Default
    @OneToMany(mappedBy = "posting", fetch = FetchType.LAZY)
    private List<JobApplication> applications = new ArrayList<>();

    @Version
    private Long version;

    public void close() {
        if (status == PostingStatus.CLOSED) {
            throw new BusinessException(ErrorCode.INVALID_POSTING_STATE, "İlan zaten kapalı.");
        }
        this.status = PostingStatus.CLOSED;
    }

    public void reopen() {
        if (status == PostingStatus.OPEN) {
            throw new BusinessException(ErrorCode.INVALID_POSTING_STATE, "İlan zaten açık.");
        }
        this.status = PostingStatus.OPEN;
    }
}
