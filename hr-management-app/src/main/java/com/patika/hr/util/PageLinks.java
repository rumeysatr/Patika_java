package com.patika.hr.util;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Builds pagination links for Thymeleaf views. Registered as the {@code pages} bean.
 */
@Component("pages")
public class PageLinks {

    public String url(String basePath, int page, int size,
                      String query, String department, String status, String type) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(basePath)
                .queryParam("page", Math.max(page, 0))
                .queryParam("size", size);
        addIfPresent(builder, "query", query);
        addIfPresent(builder, "department", department);
        addIfPresent(builder, "status", status);
        addIfPresent(builder, "type", type);
        return builder.build().encode().toUriString();
    }

    public List<Integer> window(Page<?> page) {
        int totalPages = page.getTotalPages();
        if (totalPages <= 0) {
            return List.of();
        }
        int start = Math.max(0, Math.min(page.getNumber() - 2, totalPages - 5));
        int end = Math.min(totalPages, start + 5);
        return IntStream.range(start, end).boxed().toList();
    }

    private void addIfPresent(UriComponentsBuilder builder, String name, String value) {
        if (StringUtils.hasText(value)) {
            builder.queryParam(name, value);
        }
    }
}
