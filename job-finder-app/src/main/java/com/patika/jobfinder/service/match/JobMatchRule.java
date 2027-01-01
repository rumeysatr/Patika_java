package com.patika.jobfinder.service.match;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;

/**
 * Strategy interface for one matching criterion between a job seeker and a job posting.
 */
public interface JobMatchRule {

    int weight();

    boolean matches(JobSeeker seeker, JobPosting posting);

    String requirementLabel(JobPosting posting);
}
