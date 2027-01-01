package com.patika.onlinecv.service.command;

import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;

public record ProfileUpdateCommand(
        Long userId,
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
        String departmentName,
        Integer graduationYear,
        MilitaryStatus militaryStatus,
        String skills,
        String languages,
        String certificates,
        String workExperience,
        String summary,
        CvRetentionPeriod retentionPeriod
) {
}
