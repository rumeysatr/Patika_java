package com.patika.onlinecv.service.score;

import java.util.List;

/**
 * Result of one CV scoring strategy.
 */
public record CvScoreResult(
        int score,
        List<String> missingItems
) {
}
