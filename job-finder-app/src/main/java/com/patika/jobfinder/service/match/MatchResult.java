package com.patika.jobfinder.service.match;

import java.util.List;

/**
 * Result of comparing a job seeker profile with a job posting.
 */
public record MatchResult(
        int score,
        boolean suitable,
        List<String> matchedRequirements,
        List<String> missingRequirements
) {
}
