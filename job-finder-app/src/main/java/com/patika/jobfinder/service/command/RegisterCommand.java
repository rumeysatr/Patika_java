package com.patika.jobfinder.service.command;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

public record RegisterCommand(
        String firstName,
        String lastName,
        String username,
        String email,
        String phone,
        City city,
        JobField field,
        int experienceYears,
        EducationLevel educationLevel,
        MilitaryStatus militaryStatus,
        String skills,
        String workExperience,
        String about,
        String rawPassword
) {
}
