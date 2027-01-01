package com.patika.jobfinder.service.command;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

public record ProfileUpdateCommand(
        Long jobSeekerId,
        String firstName,
        String lastName,
        String email,
        String phone,
        City city,
        JobField field,
        int experienceYears,
        EducationLevel educationLevel,
        MilitaryStatus militaryStatus,
        String skills,
        String workExperience,
        String about
) {
}
