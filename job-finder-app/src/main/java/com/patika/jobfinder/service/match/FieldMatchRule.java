package com.patika.jobfinder.service.match;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;

@Component
public class FieldMatchRule implements JobMatchRule {

    @Override
    public int weight() {
        return 35;
    }

    @Override
    public boolean matches(JobSeeker seeker, JobPosting posting) {
        return seeker.getField() == posting.getField();
    }

    @Override
    public String requirementLabel(JobPosting posting) {
        return "Alan: " + posting.getField().getLabel();
    }
}
