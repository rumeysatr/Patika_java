package com.patika.onlinecv.service;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.CvScoreType;
import com.patika.onlinecv.service.score.CvScoreResult;
import com.patika.onlinecv.service.score.CvScoreStrategy;
import com.patika.onlinecv.service.score.CvScoreSummary;

/**
 * Runs every injected CV scoring strategy and exposes the results as one summary.
 */
@Service
public class CvScoreService {

    private final Map<CvScoreType, CvScoreStrategy> strategies;

    public CvScoreService(List<CvScoreStrategy> strategyList) {
        this.strategies = strategyList.stream().collect(Collectors.toMap(
                CvScoreStrategy::type,
                Function.identity(),
                (first, second) -> {
                    throw new IllegalStateException("Duplicate CV score strategy for " + first.type());
                },
                () -> new EnumMap<>(CvScoreType.class)));

        Arrays.stream(CvScoreType.values())
                .filter(type -> !strategies.containsKey(type))
                .findFirst()
                .ifPresent(type -> {
                    throw new IllegalStateException("No CV score strategy registered for " + type);
                });
    }

    public CvScoreSummary evaluate(CvUser user) {
        CvScoreResult strength = strategies.get(CvScoreType.STRENGTH).evaluate(user);
        CvScoreResult completeness = strategies.get(CvScoreType.COMPLETENESS).evaluate(user);
        return new CvScoreSummary(
                strength.score(),
                completeness.score(),
                strength.missingItems(),
                completeness.missingItems());
    }
}
