package com.patika.onlinecv.dto;

import com.patika.onlinecv.domain.enums.JobField;

public record FieldStat(
        JobField field,
        String fieldLabel,
        long userCount,
        int sharePercent
) {
}
