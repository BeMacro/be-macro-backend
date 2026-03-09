package com.bemacro.widget.application.util;

import com.bemacro.widget.application.dto.request.PageCriteria;
import java.util.List;

public final class InMemoryPageUtil {

    private InMemoryPageUtil() {
    }

    public static <T> PageResult<T> paginate(List<T> items, PageCriteria criteria) {
        PageCriteria effective = criteria != null ? criteria
                : PageCriteria.builder().page(0).size(10).build();
        int from = effective.getPage() * effective.getSize();
        int to = Math.min(from + effective.getSize(), items.size());
        List<T> content = from >= items.size() ? List.of() : items.subList(from, to);
        return new PageResult<>(content, items.size());
    }

    public record PageResult<T>(List<T> content, long total) {
    }
}
