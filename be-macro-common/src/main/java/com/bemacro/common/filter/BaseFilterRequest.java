package com.bemacro.common.filter;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Base class for all filter/search requests.
 * Provides common pagination and sorting functionality.
 */
@Data
public abstract class BaseFilterRequest {

    @Min(value = 0, message = "Page number cannot be negative")
    private int page = 0;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size cannot exceed 100")
    private int size = 10;

    private String sortBy;

    private String sortDirection = "DESC";

    /**
     * Convert to Spring Pageable with sorting
     */
    public Pageable toPageable() {
        if (sortBy == null || sortBy.isBlank()) {
            return PageRequest.of(page, size);
        }
        return PageRequest.of(page, size, toSort());
    }

    /**
     * Convert to Spring Pageable with default sort field
     */
    public Pageable toPageable(String defaultSortBy) {
        String effectiveSortBy = (sortBy != null && !sortBy.isBlank()) ? sortBy : defaultSortBy;
        if (effectiveSortBy == null || effectiveSortBy.isBlank()) {
            return PageRequest.of(page, size);
        }
        Sort sort = "DESC".equalsIgnoreCase(sortDirection)
                ? Sort.by(effectiveSortBy).descending()
                : Sort.by(effectiveSortBy).ascending();
        return PageRequest.of(page, size, sort);
    }

    /**
     * Convert to Spring Sort
     */
    public Sort toSort() {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.unsorted();
        }
        return "DESC".equalsIgnoreCase(sortDirection)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
    }

    /**
     * Convert to Spring Sort with default field
     */
    public Sort toSort(String defaultSortBy) {
        String effectiveSortBy = (sortBy != null && !sortBy.isBlank()) ? sortBy : defaultSortBy;
        if (effectiveSortBy == null || effectiveSortBy.isBlank()) {
            return Sort.unsorted();
        }
        return "DESC".equalsIgnoreCase(sortDirection)
                ? Sort.by(effectiveSortBy).descending()
                : Sort.by(effectiveSortBy).ascending();
    }
}
