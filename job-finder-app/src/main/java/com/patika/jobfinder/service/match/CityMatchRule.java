package com.patika.jobfinder.service.match;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;

@Component
public class CityMatchRule implements JobMatchRule {

    @Override
    public int weight() {
        return 15;
    }

    @Override
    public boolean matches(JobSeeker seeker, JobPosting posting) {
        return seeker.getCity() == posting.getCity();
    }

    @Override
    public String requirementLabel(JobPosting posting) {
        return "Şehir: " + posting.getCity().getLabel();
    }
}
