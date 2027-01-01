package com.patika.jobfinder.service.match;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;

@Component
public class ExperienceMatchRule implements JobMatchRule {

    @Override
    public int weight() {
        return 25;
    }

    @Override
    public boolean matches(JobSeeker seeker, JobPosting posting) {
        return seeker.getExperienceYears() >= posting.getMinExperienceYears();
    }

    @Override
    public String requirementLabel(JobPosting posting) {
        return "En az " + posting.getMinExperienceYears() + " yıl deneyim";
    }
}
