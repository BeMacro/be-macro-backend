package com.bemacro.widget.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Abstract base class that provides common utilities to all widgets.
 * Provides Statistics Engine, date/time utilities, pagination, and filter extraction.
 */
public abstract class BaseWidgetProvider<T extends WidgetData, R extends WidgetRequest>
        implements WidgetProvider<T, R> {

    @Autowired
    protected StatisticsCalculator stats;

    /**
     * Helper to validate common request fields if needed.
     */
    protected void validateRequest(R request) {
        Assert.validateNotNull(request.getAnalysisId(), "error.analysisIdRequired");
    }

    // ==================== Date Range Utilities ====================

    /**
     * Gets the effective date range from the request, with optional defaults.
     *
     * @param request The widget request
     * @param defaultDays Number of days to look back if no date range specified (0 means no default)
     * @return The date range (may be null if no default specified and request has no range)
     */
    protected DateRange getEffectiveDateRange(R request, int defaultDays) {
        DateRange range = request.getDateRange();
        if (range != null && range.getStartDate() != null && range.getEndDate() != null) {
            return range;
        }
        if (defaultDays > 0) {
            LocalDate endDate = LocalDate.now();
            LocalDate startDate = endDate.minusDays(defaultDays);
            return DateRange.builder()
                    .startDate(startDate)
                    .endDate(endDate)
                    .build();
        }
        return range;
    }

    /**
     * Converts a LocalDate to start-of-day Instant in UTC.
     */
    protected Instant toStartOfDayUtc(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    /**
     * Converts a LocalDate to end-of-day Instant in UTC (23:59:59.999999999).
     */
    protected Instant toEndOfDayUtc(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
    }

    /**
     * Converts a LocalDate to start-of-day Instant in system default timezone.
     */
    protected Instant toStartOfDayLocal(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    /**
     * Converts a LocalDate to end-of-day Instant in system default timezone.
     */
    protected Instant toEndOfDayLocal(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusNanos(1);
    }

    // ==================== Filter Utilities ====================

    /**
     * Gets a filter value from the request, or null if not present.
     */
    protected Object getFilter(R request, String key) {
        if (request.getFilters() == null) {
            return null;
        }
        return request.getFilters().get(key);
    }

    /**
     * Gets a filter value as String, or null if not present/empty.
     */
    protected String getFilterAsString(R request, String key) {
        Object value = getFilter(request, key);
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        return value.toString().trim();
    }

    /**
     * Gets a required filter value. Throws IllegalArgumentException if missing.
     */
    protected String getRequiredFilter(R request, String filterName) {
        String value = getFilterAsString(request, filterName);
        Assert.notNull(value, ErrorCode.VALIDATION_ERROR, "error.filterRequired", filterName);
        return value;
    }

    /**
     * Extracts a Set of strings from a filter that could be a List, Collection, or comma-separated string.
     */
    protected Set<String> extractSetFromFilter(R request, String key) {
        Object value = getFilter(request, key);
        if (value == null) {
            return Set.of();
        }
        if (value instanceof Collection<?> col) {
            return col.stream()
                    .filter(e -> e != null && !e.toString().isBlank())
                    .map(e -> e.toString().trim())
                    .collect(Collectors.toSet());
        }
        if (value instanceof String str && !str.isBlank()) {
            return Stream.of(str.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet());
        }
        return Set.of();
    }

    // ==================== Pagination Utilities ====================

    /**
     * Applies pagination to a list of items.
     *
     * @param items The full list of items
     * @param page  Page criteria (page number and size)
     * @return Paginated subset of items
     */
    protected <I> List<I> applyPagination(List<I> items, PageCriteria page) {
        if (items == null || items.isEmpty()) {
            return items;
        }
        if (page == null) {
            return items;
        }
        int pageNum = page.getPage();
        int size = page.getSize();
        if (size <= 0) {
            return items;
        }
        int skip = pageNum * size;
        if (skip >= items.size()) {
            return List.of();
        }
        return items.stream()
                .skip(skip)
                .limit(size)
                .collect(Collectors.toList());
    }

    /**
     * Checks if the date range is defined in the request.
     */
    protected boolean hasDateRange(R request) {
        DateRange range = request.getDateRange();
        return range != null && range.getStartDate() != null && range.getEndDate() != null;
    }

    // ==================== Trend Utilities ====================

    /**
     * Determines the direction of the trend based on the change value.
     *
     * @param change The calculated change (absolute or percentage)
     * @return INCREASED if positive, DECREASED if negative, STABLE if 0.
     */
    protected TrendDirection calculateTrendDirection(double change) {
        if (Math.abs(change) < 0.0001) {
            return TrendDirection.STABLE;
        }
        return change > 0 ? TrendDirection.INCREASED : TrendDirection.DECREASED;
    }
}
