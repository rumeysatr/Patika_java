package com.patika.jobfinder.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.service.match.JobMatchRule;
import com.patika.jobfinder.service.match.MatchResult;

/**
 * Evaluates a job seeker against a job posting by combining every {@link JobMatchRule}
 * strategy injected by Spring. Scores add up to 100.
 */
@Service
public class JobMatchService {

    private final List<JobMatchRule> rules;

    public JobMatchService(List<JobMatchRule> rules) {
        this.rules = rules.stream()
                .sorted(Comparator.comparingInt(JobMatchRule::weight).reversed())
                .toList();
    }

    public MatchResult evaluate(JobSeeker seeker, JobPosting posting) {
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        int score = 0;

        for (JobMatchRule rule : rules) {
            if (rule.matches(seeker, posting)) {
                score += rule.weight();
                matched.add(rule.requirementLabel(posting));
            } else {
                missing.add(rule.requirementLabel(posting));
            }
        }
        return new MatchResult(score, missing.isEmpty(), List.copyOf(matched), List.copyOf(missing));
    }
}
