package com.patika.jobfinder.util;

import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Clamps user-supplied paging parameters to safe values and builds encoded filter query strings.
 */
public final class PagingUtils {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(5, 10, 20, 50);

    private PagingUtils() {
    }

    public static Pageable pageable(int page, int size, Sort sort) {
        int safePage = Math.max(page, 0);
        int safeSize = ALLOWED_PAGE_SIZES.contains(size) ? size : DEFAULT_PAGE_SIZE;
        return PageRequest.of(safePage, safeSize, sort);
    }

    public static int safeSize(Integer size) {
        if (size != null && ALLOWED_PAGE_SIZES.contains(size)) {
            return size;
        }
        return DEFAULT_PAGE_SIZE;
    }

    public static String filterQuery(Map<String, String> filters) {
        UriComponentsBuilder builder = UriComponentsBuilder.newInstance();
        filters.forEach((key, value) -> {
            if (StringUtils.hasText(value)) {
                builder.queryParam(key, value);
            }
        });
        String query = builder.build().encode().toUriString();
        return query.startsWith("?") ? query.substring(1) : query;
    }
}
