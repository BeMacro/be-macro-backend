package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.input.BottleneckEvaluationPort;
import com.bemacro.git.application.service.bottleneck.BottleneckDetectionService;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckItem;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Git module's implementation of core's BottleneckEvaluationPort.
 * Runs detection via BottleneckDetectionService and returns results in standard format.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BottleneckEvaluationPortAdapter implements BottleneckEvaluationPort {

    private final BottleneckDetectionService bottleneckDetectionService;

    @Override
    public List<BottleneckResultDto> evaluate(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        LocalDate startDate = LocalDate.ofInstant(rangeStart, ZoneOffset.UTC);
        LocalDate endDate = LocalDate.ofInstant(rangeEnd, ZoneOffset.UTC);
        BottleneckResponse response = bottleneckDetectionService.detectBottlenecks(contextId, startDate, endDate);
        List<BottleneckResultDto> list = new ArrayList<>();
        Instant detectedAt = Instant.now();
        if (response.getPrBottlenecks() != null) {
            for (BottleneckItem item : response.getPrBottlenecks()) {
                list.add(toDto(contextId, item, "PR", detectedAt, rangeStart, rangeEnd));
            }
        }
        if (response.getCommitBottlenecks() != null) {
            for (BottleneckItem item : response.getCommitBottlenecks()) {
                list.add(toDto(contextId, item, "COMMIT", detectedAt, rangeStart, rangeEnd));
            }
        }
        return list;
    }

    private BottleneckResultDto toDto(UUID contextId, BottleneckItem item, String subjectType,
                                      Instant detectedAt, Instant rangeStart, Instant rangeEnd) {
        Map<String, Object> payload = new HashMap<>();
        if (item.getAffectedPrs() != null) payload.put("affectedPrs", item.getAffectedPrs());
        if (item.getAffectedFiles() != null) payload.put("affectedFiles", item.getAffectedFiles());
        if (item.getAffectedCommits() != null) payload.put("affectedCommits", item.getAffectedCommits());
        String subjectId = null;
        if (item.getAffectedPrs() != null && !item.getAffectedPrs().isEmpty() && item.getAffectedPrs().get(0).getId() != null) {
            subjectId = item.getAffectedPrs().get(0).getId().toString();
        } else if (item.getAffectedCommits() != null && !item.getAffectedCommits().isEmpty() && item.getAffectedCommits().get(0).getSha() != null) {
            subjectId = item.getAffectedCommits().get(0).getSha();
        }
        return BottleneckResultDto.builder()
                .contextId(contextId)
                .ruleCode(item.getType().name())
                .severity(item.getSeverity().name())
                .rootCauseMessage(item.getDescription())
                .subjectType(subjectType)
                .subjectId(subjectId)
                .affectedCount(item.getAffectedCount() != null ? item.getAffectedCount() : 0)
                .payload(payload.isEmpty() ? null : payload)
                .detectedAt(detectedAt)
                .dateRangeStart(rangeStart)
                .dateRangeEnd(rangeEnd)
                .build();
    }
}
