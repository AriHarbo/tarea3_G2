
package com.example.menu.shared.domain;

import java.util.Locale;

/** Represents pagination, search and ordering parameters. */
public record PageQuery(
        int page,
        int size,
        String search,
        String status,
        String sortBy,
        String direction
) {
    public PageQuery {

        if (page < 0) {
            throw new IllegalArgumentException("Invalid page");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Invalid page size");
        }

        search = search == null ? "" : search.trim();

        if (search.length() > 150) {
            throw new IllegalArgumentException("Search is too long");
        }

        status = status == null
                ? "ALL"
                : status.toUpperCase(Locale.ROOT);

        if (!status.equals("ALL")
                && !status.equals("ACTIVE")
                && !status.equals("INACTIVE")) {

            throw new IllegalArgumentException("Invalid status");
        }

        direction = direction == null
                ? "ASC"
                : direction.toUpperCase(Locale.ROOT);

        if (!direction.equals("ASC")
                && !direction.equals("DESC")) {

            throw new IllegalArgumentException("Invalid sort direction");
        }
    }

    public long offset() {
        return (long) page * size;
    }
}
