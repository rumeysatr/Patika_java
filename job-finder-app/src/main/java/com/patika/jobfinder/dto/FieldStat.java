package com.patika.jobfinder.dto;

import com.patika.jobfinder.domain.enums.JobField;

public record FieldStat(
        JobField field,
        String fieldLabel,
        long candidateCount,
        int sharePercent
) {
}
