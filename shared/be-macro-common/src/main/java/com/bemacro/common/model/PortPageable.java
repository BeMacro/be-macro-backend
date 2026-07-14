package com.bemacro.common.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PortPageable {
    int page;
    int size;
    String sortField;
    SortDirection sortDirection;

    public static PortPageable unpaged() {
        return PortPageable.builder().page(0).size(Integer.MAX_VALUE).build();
    }

    public static PortPageable of(int page, int size) {
        return PortPageable.builder().page(page).size(size).build();
    }

    public static PortPageable of(int page, int size, String sortField, SortDirection sortDirection) {
        return PortPageable.builder().page(page).size(size).sortField(sortField).sortDirection(sortDirection).build();
    }

    public boolean isSorted() {
        return sortField != null && sortDirection != null;
    }
}
