package com.bemacro.widgetexport.application.service;

import com.bemacro.widgetexport.application.model.ExportHistoryFilterRequest;
import com.bemacro.widgetexport.application.model.ExportHistoryResponse;
import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.domain.model.ExportHistoryInfo;
import com.bemacro.widgetexport.infrastructure.registry.ExportPersistenceRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportHistoryQueryService {

    private final ExportPersistenceRegistry persistenceRegistry;

    public Page<ExportHistoryResponse> getHistory(String createdBy, ExportHistoryFilterRequest filter) {
        List<ExportHistoryInfo> allHistory = new ArrayList<>();

        // Aggregate history from all namespace ports
        for (ExportPersistencePort port : persistenceRegistry.getAllPorts()) {
            Page<ExportHistoryInfo> page = port.getHistory(createdBy,
                    PageRequest.of(0, 1000, Sort.by(Sort.Direction.DESC, "occurredAt")));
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

        return new PageImpl<>(pageContent,
                PageRequest.of(filter.getPage(), filter.getSize()),
                allHistory.size());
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
