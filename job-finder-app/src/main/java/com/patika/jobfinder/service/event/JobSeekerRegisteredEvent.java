package com.patika.jobfinder.service.event;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

public record JobSeekerRegisteredEvent(
        LocalDateTime registeredAt,
        Long jobSeekerId,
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
