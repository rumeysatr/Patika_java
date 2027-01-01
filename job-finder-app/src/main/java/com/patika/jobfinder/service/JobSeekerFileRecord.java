package com.patika.jobfinder.service;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

/**
 * CSV row for a job seeker. Deliberately contains no password or password hash.
 */
public record JobSeekerFileRecord(
        LocalDateTime createdAt,
        Long id,
        String username,
        String firstName,
        String lastName,
        String email,
        String phone,
        City city,
        JobField field,
        int experienceYears,
        EducationLevel educationLevel,
        MilitaryStatus militaryStatus,
        AccountStatus accountStatus
) {
}
