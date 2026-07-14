package com.bemacro.common.model;

import lombok.Builder;
import lombok.Value;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Generic paginated response wrapper.
 * Use this for all paginated API responses.
 *
 * @param <T> Content type
 */
@Value
@Builder
public class PageResponse<T> {

    List<T> content;
    int page;
    int size;
    long totalElements;
    int totalPages;
    boolean hasNext;
    boolean hasPrevious;

    /**
     * Create PageResponse from Spring Page
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return PageResponse.<T>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .hasNext(page.hasNext())
                .hasPrevious(page.hasPrevious())
                .build();
    }

    /**
     * Create PageResponse from Spring Page with mapping function
     */
    public static <T, R> PageResponse<R> from(Page<T> page, Function<T, R> mapper) {
        List<R> mappedContent = page.getContent().stream()
                .map(mapper)
                .toList();

        return PageResponse.<R>builder()
                .content(mappedContent)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .hasNext(page.hasNext())
                .hasPrevious(page.hasPrevious())
                .build();
    }

    /**
     * Create PageResponse from PortPage
     */
    public static <T> PageResponse<T> from(PortPage<T> portPage) {
        return PageResponse.<T>builder()
                .content(portPage.getContent())
                .page(portPage.getPage())
                .size(portPage.getSize())
                .totalElements(portPage.getTotalElements())
                .totalPages(portPage.getTotalPages())
                .hasNext(portPage.hasNext())
                .hasPrevious(portPage.hasPrevious())
                .build();
    }

    /**
     * Create PageResponse from PortPage with mapping function
     */
    public static <T, R> PageResponse<R> from(PortPage<T> portPage, Function<T, R> mapper) {
        List<R> mappedContent = portPage.getContent().stream()
                .map(mapper)
                .toList();

        return PageResponse.<R>builder()
                .content(mappedContent)
                .page(portPage.getPage())
                .size(portPage.getSize())
                .totalElements(portPage.getTotalElements())
                .totalPages(portPage.getTotalPages())
                .hasNext(portPage.hasNext())
                .hasPrevious(portPage.hasPrevious())
                .build();
    }
}
