package com.patika.atm.util;

import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Clamps user-supplied paging parameters to safe values.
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
}
