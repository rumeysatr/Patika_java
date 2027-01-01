package com.patika.onlinecv.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * CV owner (system user). Many CV users belong to one HR admin ({@code admin_id} owning side).
 * KVKK consent and retention date are stored explicitly so HR can filter by retention state.
 */
@Entity
@Table(name = "cv_users", indexes = {
        @Index(name = "idx_cv_users_admin", columnList = "admin_id"),
        @Index(name = "idx_cv_users_username", columnList = "username"),
        @Index(name = "idx_cv_users_field", columnList = "field"),
        @Index(name = "idx_cv_users_city", columnList = "city"),
        @Index(name = "idx_cv_users_retention", columnList = "cv_retention_until")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class CvUser extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private City city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private JobField field;

    @Column(length = 120)
    private String headline;

    @Builder.Default
    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 20)
    private EducationLevel educationLevel;

    @Column(name = "school_name", length = 150)
    private String schoolName;

    @Column(name = "department_name", length = 120)
    private String departmentName;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "military_status", nullable = false, length = 20)
    private MilitaryStatus militaryStatus;

    @Column(length = 600)
    private String skills;

    @Column(length = 300)
    private String languages;

    @Column(length = 400)
    private String certificates;

    @Column(name = "work_experience", length = 4000)
    private String workExperience;

    @Column(length = 1500)
    private String summary;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Builder.Default
    @Column(name = "account_status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Builder.Default
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "last_login_ip", length = 45)
    private String lastLoginIp;

    @Builder.Default
    @Column(name = "kvkk_consent", nullable = false)
    private boolean kvkkConsent = false;

    @Column(name = "consent_at")
    private LocalDateTime consentAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "retention_period", nullable = false, length = 20)
    private CvRetentionPeriod retentionPeriod;

    @Column(name = "cv_retention_until", nullable = false)
    private LocalDate cvRetentionUntil;

    @Column(name = "cv_updated_at")
    private LocalDateTime cvUpdatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private Admin admin;

    @Version
    private Long version;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isBlocked() {
        return accountStatus == AccountStatus.BLOCKED;
    }
}
