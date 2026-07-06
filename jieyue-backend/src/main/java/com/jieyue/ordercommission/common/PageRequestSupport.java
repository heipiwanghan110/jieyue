package com.jieyue.ordercommission.common;

import org.springframework.data.domain.PageRequest;

public final class PageRequestSupport {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    private PageRequestSupport() {
    }

    public static int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    public static PageRequest of(int page, int size) {
        return PageRequest.of(Math.max(page, 0), clampSize(size));
    }
}
