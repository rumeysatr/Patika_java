package com.patika.jobfinder.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.AuditEvent;
import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.dto.AuditView;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.dto.JobSeekerDetail;
import com.patika.jobfinder.dto.JobSeekerSummary;
import com.patika.jobfinder.dto.LoginEventView;
import com.patika.jobfinder.service.match.MatchResult;

/**
 * Maps entities to read models. Must be called inside an active transaction when lazy
 * associations are accessed.
 */
@Component
public class ViewMapper {

    public static final String MASKED_PASSWORD = "••••••••";

    public JobSeekerSummary toSeekerSummary(JobSeeker seeker) {
        return new JobSeekerSummary(
                seeker.getId(),
                seeker.getFullName(),
                seeker.getFirstName(),
                seeker.getLastName(),
                seeker.getUsername(),
                seeker.getEmail(),
                seeker.getPhone(),
                seeker.getCity(),
                seeker.getCity().getLabel(),
                seeker.getField(),
                seeker.getField().getLabel(),
                seeker.getExperienceYears(),
                seeker.getEducationLevel(),
                seeker.getEducationLevel().getLabel(),
                seeker.getMilitaryStatus(),
                seeker.getMilitaryStatus().getLabel(),
                seeker.getSkills(),
                seeker.getAccountStatus(),
                seeker.getAccountStatus().getLabel(),
                seeker.getFailedLoginAttempts(),
                seeker.getLastLoginAt(),
                seeker.getCreatedAt());
    }

    public JobSeekerDetail toSeekerDetail(JobSeeker seeker,
                                          long applicationCount,
                                          long activeApplicationCount,
                                          long acceptedApplicationCount) {
        Admin admin = seeker.getAdmin();
        return new JobSeekerDetail(
                seeker.getId(),
                seeker.getFullName(),
                seeker.getFirstName(),
                seeker.getLastName(),
                seeker.getUsername(),
                seeker.getEmail(),
                seeker.getPhone(),
                seeker.getCity(),
                seeker.getCity().getLabel(),
                seeker.getField(),
                seeker.getField().getLabel(),
                seeker.getExperienceYears(),
                seeker.getEducationLevel(),
                seeker.getEducationLevel().getLabel(),
                seeker.getMilitaryStatus(),
                seeker.getMilitaryStatus().getLabel(),
                seeker.getSkills(),
                seeker.getWorkExperience(),
                seeker.getAbout(),
                seeker.getAccountStatus(),
                seeker.getAccountStatus().getLabel(),
                seeker.getFailedLoginAttempts(),
                seeker.getLastLoginAt(),
                seeker.getLastLoginIp(),
                seeker.getCreatedAt(),
                MASKED_PASSWORD,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getCompanyName() : null,
                applicationCount,
                activeApplicationCount,
                acceptedApplicationCount);
    }

    public JobPostingView toPostingView(JobPosting posting, MatchResult match, long applicationCount) {
        Admin company = posting.getCompany();
        return new JobPostingView(
                posting.getId(),
                posting.getTitle(),
                company != null ? company.getId() : null,
                company != null ? company.getCompanyName() : "-",
                posting.getField(),
                posting.getField().getLabel(),
                posting.getCity(),
                posting.getCity().getLabel(),
                posting.getEmploymentType(),
                posting.getEmploymentType().getLabel(),
                posting.getMinExperienceYears(),
                posting.getRequiredEducation(),
                posting.getRequiredEducation().getLabel(),
                posting.isMilitaryRequired(),
                posting.getSkills(),
                posting.getDescription(),
                posting.getSalaryMin(),
                posting.getSalaryMax(),
                posting.getStatus(),
                posting.getStatus().getLabel(),
                posting.getCreatedAt(),
                applicationCount,
                match != null ? match.score() : null,
                match != null ? match.suitable() : null,
                match != null ? match.matchedRequirements() : List.of(),
                match != null ? match.missingRequirements() : List.of());
    }

    public JobApplicationView toApplicationView(JobApplication application, Integer matchScore) {
        JobPosting posting = application.getPosting();
        JobSeeker applicant = application.getApplicant();
        Admin reviewer = application.getReviewedBy();
        return new JobApplicationView(
                application.getId(),
                application.getReferenceNo(),
                posting != null ? posting.getId() : null,
                posting != null ? posting.getTitle() : "-",
                posting != null && posting.getCompany() != null ? posting.getCompany().getCompanyName() : "-",
                posting != null ? posting.getField().getLabel() : "-",
                posting != null ? posting.getCity().getLabel() : "-",
                applicant != null ? applicant.getId() : null,
                applicant != null ? applicant.getFullName() : "-",
                applicant != null ? applicant.getField().getLabel() : "-",
                applicant != null ? applicant.getExperienceYears() : 0,
                applicant != null ? applicant.getEducationLevel().getLabel() : "-",
                applicant != null ? applicant.getMilitaryStatus().getLabel() : "-",
                applicant != null ? applicant.getSkills() : null,
                application.getStatus(),
                application.getStatus().getLabel(),
                application.getCoverLetter(),
                application.getCreatedAt(),
                reviewer != null ? reviewer.getFullName() : null,
                application.getReviewedAt(),
                application.getUpdatedAt(),
                matchScore);
    }

    public AuditView toAuditView(AuditEvent event) {
        JobSeeker seeker = event.getJobSeeker();
        return new AuditView(
                event.getId(),
                event.getType(),
                event.getType().getLabel(),
                event.getActorUsername(),
                seeker != null ? seeker.getId() : null,
                seeker != null ? seeker.getFullName() : null,
                event.getReferenceNo(),
                event.getMessage(),
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public LoginEventView toLoginEventView(AuditEvent event) {
        JobSeeker seeker = event.getJobSeeker();
        return new LoginEventView(
                event.getId(),
                seeker != null ? seeker.getId() : null,
                event.getActorUsername(),
                seeker != null ? seeker.getFullName() : null,
                seeker != null ? seeker.getEmail() : null,
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public JobSeekerFileRecord toSeekerFileRecord(JobSeeker seeker) {
        return new JobSeekerFileRecord(
                seeker.getCreatedAt(),
                seeker.getId(),
                seeker.getUsername(),
                seeker.getFirstName(),
                seeker.getLastName(),
                seeker.getEmail(),
                seeker.getPhone(),
                seeker.getCity(),
                seeker.getField(),
                seeker.getExperienceYears(),
                seeker.getEducationLevel(),
                seeker.getMilitaryStatus(),
                seeker.getAccountStatus());
    }

    public JobPostingFileRecord toPostingFileRecord(JobPosting posting) {
        return new JobPostingFileRecord(
                posting.getCreatedAt(),
                posting.getId(),
                posting.getTitle(),
                posting.getCompany() != null ? posting.getCompany().getCompanyName() : "",
                posting.getField(),
                posting.getCity(),
                posting.getEmploymentType(),
                posting.getMinExperienceYears(),
                posting.getRequiredEducation(),
                posting.isMilitaryRequired(),
                posting.getStatus(),
                posting.getSalaryMin(),
                posting.getSalaryMax());
    }

    public JobApplicationFileRecord toApplicationFileRecord(JobApplication application) {
        return new JobApplicationFileRecord(
                application.getCreatedAt(),
                application.getReferenceNo(),
                application.getPosting() != null ? application.getPosting().getTitle() : "",
                application.getApplicant() != null ? application.getApplicant().getUsername() : "",
                application.getStatus(),
                application.getCoverLetter());
    }
}
