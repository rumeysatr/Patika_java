package com.patika.jobfinder.service.match;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;

@Component
public class MilitaryMatchRule implements JobMatchRule {

    @Override
    public int weight() {
        return 10;
    }

    @Override
    public boolean matches(JobSeeker seeker, JobPosting posting) {
        return !posting.isMilitaryRequired() || seeker.getMilitaryStatus().satisfiesRequirement();
    }

    @Override
    public String requirementLabel(JobPosting posting) {
        return posting.isMilitaryRequired() ? "Askerlik yapılmış veya muaf olmalı" : "Askerlik şartı yok";
    }
}
