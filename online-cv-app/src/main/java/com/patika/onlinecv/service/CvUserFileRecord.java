package com.patika.onlinecv.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;

/**
 * CSV row for a CV user. Deliberately contains no password or password hash.
 */
public record CvUserFileRecord(
        LocalDateTime createdAt,
        Long id,
        String username,
        String firstName,
        String lastName,
        String email,
        String phone,
        City city,
        JobField field,
        String headline,
        int experienceYears,
        EducationLevel educationLevel,
        String schoolName,
        MilitaryStatus militaryStatus,
        CvRetentionPeriod retentionPeriod,
        LocalDate cvRetentionUntil,
        boolean kvkkConsent,
        AccountStatus accountStatus
) {
}
