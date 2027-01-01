package com.patika.onlinecv.service.score;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.CvScoreType;

/**
 * Strategy interface for CV scoring. Implementations are Spring beans and are combined by
 * {@code CvScoreService}.
 */
public interface CvScoreStrategy {

    CvScoreType type();

    CvScoreResult evaluate(CvUser user);
}
