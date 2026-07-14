package com.bemacro.widgetexport.application.service;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import com.bemacro.widgetexport.application.model.ExportHistoryFilterRequest;
import com.bemacro.widgetexport.application.model.ExportHistoryResponse;
import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.domain.model.ExportHistoryInfo;
import com.bemacro.widgetexport.application.port.output.ExportPersistenceLookupPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportHistoryQueryService {

    private final ExportPersistenceLookupPort persistenceRegistry;

    public PortPage<ExportHistoryResponse> getHistory(String createdBy, ExportHistoryFilterRequest filter) {
        List<ExportHistoryInfo> allHistory = new ArrayList<>();

        // Aggregate history from all namespace ports
        for (ExportPersistencePort port : persistenceRegistry.getAllPorts()) {
            PortPage<ExportHistoryInfo> page = port.getHistory(createdBy,
                    PortPageable.of(0, 1000, "occurredAt", SortDirection.DESC));
            allHistory.addAll(page.getContent());
        }

        // Sort by occurredAt descending
        allHistory.sort(Comparator.comparing(ExportHistoryInfo::occurredAt).reversed());

        // Apply pagination
        int start = filter.getPage() * filter.getSize();
        int end = Math.min(start + filter.getSize(), allHistory.size());

        List<ExportHistoryResponse> pageContent = allHistory.subList(
                Math.min(start, allHistory.size()),
                Math.min(end, allHistory.size())
        ).stream().map(this::toResponse).toList();

        int totalPages = allHistory.size() == 0 ? 0 : (int) Math.ceil((double) allHistory.size() / filter.getSize());
        boolean hasNext = end < allHistory.size();
        boolean hasPrevious = filter.getPage() > 0;

        return PortPage.<ExportHistoryResponse>builder()
                .content(pageContent)
                .page(filter.getPage())
                .size(filter.getSize())
                .totalElements(allHistory.size())
                .totalPages(totalPages)
                .hasNext(hasNext)
                .hasPrevious(hasPrevious)
                .build();
    }

    private ExportHistoryResponse toResponse(ExportHistoryInfo info) {
        return ExportHistoryResponse.builder()
                .id(info.id())
                .exportJobId(info.exportJobId())
                .widgetType(info.widgetType())
                .format(info.format())
                .status(info.status())
                .rowCount(info.rowCount())
                .fileSize(info.fileSize())
                .durationMs(info.durationMs())
                .occurredAt(info.occurredAt())
                .errorMessage(info.errorMessage())
                .build();
    }
}
