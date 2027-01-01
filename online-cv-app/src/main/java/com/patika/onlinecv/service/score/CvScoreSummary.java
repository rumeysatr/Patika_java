package com.patika.onlinecv.service.score;

import java.util.List;

/**
 * All CV score perspectives for one user.
 */
public record CvScoreSummary(
        int strength,
        int completeness,
        List<String> strengthMissingItems,
        List<String> completenessMissingItems
) {
}
