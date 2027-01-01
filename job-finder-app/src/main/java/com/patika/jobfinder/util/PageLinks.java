package com.patika.jobfinder.util;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Builds pagination links from an already encoded filter query string.
 * Registered as the {@code pages} bean for templates.
 */
@Component("pages")
public class PageLinks {

    public String url(String basePath, int page, int size, String filterQuery) {
        StringBuilder builder = new StringBuilder(basePath)
                .append("?page=").append(Math.max(page, 0))
                .append("&size=").append(size);
        if (StringUtils.hasText(filterQuery)) {
            builder.append('&').append(filterQuery);
        }
        return builder.toString();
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
}
