package com.patika.jobfinder.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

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
 * Job seeker account. Many job seekers belong to one company admin ({@code admin_id} owning side).
 */
@Entity
@Table(name = "job_seekers", indexes = {
        @Index(name = "idx_seekers_admin", columnList = "admin_id"),
        @Index(name = "idx_seekers_username", columnList = "username"),
        @Index(name = "idx_seekers_field", columnList = "field"),
        @Index(name = "idx_seekers_city", columnList = "city")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class JobSeeker extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private City city;

    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private JobField field;

    @Builder.Default
    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;

    @Column(name = "education_level", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private EducationLevel educationLevel;

    @Column(name = "military_status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private MilitaryStatus militaryStatus;

    @Column(length = 500)
    private String skills;

    @Column(name = "work_experience", length = 1500)
    private String workExperience;

    @Column(length = 500)
    private String about;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private Admin admin;

    @Builder.Default
    @OneToMany(mappedBy = "applicant", fetch = FetchType.LAZY)
    private List<JobApplication> applications = new ArrayList<>();

    @Version
    private Long version;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isBlocked() {
        return accountStatus == AccountStatus.BLOCKED;
    }
}
