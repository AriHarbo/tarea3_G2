
package com.example.menu.shared.domain;

import java.util.List;

/** Represents a paginated response. */
public record PageResult<T>(
        List<T> items,
        int page,
        int size,
        long total,
        long totalPages
) {
    public PageResult {
        items = List.copyOf(items);
    }

    public static <T> PageResult<T> of(
            List<T> items,
            PageQuery query,
            long total
    ) {
        long totalPages =
                total / query.size()
                        + (total % query.size() == 0 ? 0 : 1);

        return new PageResult<>(
                items,
                query.page(),
                query.size(),
                total,
                totalPages
        );
    }
}
