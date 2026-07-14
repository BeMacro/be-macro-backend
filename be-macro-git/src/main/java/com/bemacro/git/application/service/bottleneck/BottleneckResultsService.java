package com.bemacro.git.application.service.bottleneck;

import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.bottleneck.application.service.BottleneckResultPersistenceService;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.dto.BottleneckResponse;
import com.bemacro.git.application.dto.BottleneckSummary;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Application service: detection sonuçlarını döndürür.
 * Tarih aralığı development analysis ayarlarından (scheduler / effective) türetilir.
 * Persistence'dan okur; boşsa orchestration ile tarama tetikler.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BottleneckResultsService {

    private final DevelopmentAnalysisRepository developmentAnalysisRepository;
    private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;
    private final BottleneckResultPersistenceService bottleneckResultPersistenceService;
    private final BottleneckDetectionOrchestrationService bottleneckDetectionOrchestrationService;
    private final BottleneckResponseConverter responseConverter;

    /**
     * Analizin tarih aralığını döndürür: development analysis başlarken kullanılan (scheduler/effective) aralık.
     * Sync ve reanalysis ile aynı mantık: effective start date → bugün.
     */
    public LocalDate[] resolveDateRange(UUID analysisId) {
        DevelopmentAnalysis analysis = developmentAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", analysisId));
        LocalDate end = LocalDate.now();
        LocalDate start;
        if (analysis.getSchedulerConfig() != null) {
            start = analysis.getSchedulerConfig().getEffectiveStartDate();
        } else {
            int days = developmentAnalysisSettingsService.getSettings(analysisId).initialSyncDays();
            start = end.minusDays(days);
        }
        return new LocalDate[] { start, end };
    }

    /**
     * Detection'ı manuel tetikler. Tarih aralığı analiz ayarlarından alınır.
     * Delete + save JPA işlemleri için transaction gerekir.
     */
    @Transactional
    public void runDetection(UUID analysisId) {
        LocalDate[] range = resolveDateRange(analysisId);
        var rangeStart = range[0].atStartOfDay().toInstant(ZoneOffset.UTC);
        var rangeEnd = range[1].plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        bottleneckDetectionOrchestrationService.runDetection(analysisId, rangeStart, rangeEnd);
    }

    /**
     * Analiz için bottleneck detection sonuçlarını döndürür.
     * Tarih aralığı analiz ayarlarından alınır. Önce saklanan sonuçlar okunur; yoksa detection çalıştırılır.
     */
    public BottleneckResponse getBottlenecks(UUID analysisId) {
        try {
            LocalDate[] range = resolveDateRange(analysisId);
            LocalDate startDate = range[0];
            LocalDate endDate = range[1];
            var rangeStart = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
            var rangeEnd = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

            var fromStorage = bottleneckResultPersistenceService.getResults(analysisId, rangeStart, rangeEnd);
            BottleneckResponse response;
            if (!fromStorage.isEmpty()) {
                // Convert with context to include affected items
                response = responseConverter.convert(fromStorage, analysisId, rangeStart, rangeEnd);
            } else {
                // Run detection and fetch results
                bottleneckDetectionOrchestrationService.runDetection(analysisId, rangeStart, rangeEnd);
                fromStorage = bottleneckResultPersistenceService.getResults(analysisId, rangeStart, rangeEnd);
                response = responseConverter.convert(fromStorage, analysisId, rangeStart, rangeEnd);
            }

            attachPreviousPeriodIfAvailable(analysisId, startDate, endDate, response);
            return response;
        } catch (Exception e) {
            log.error("Error getting bottleneck results for analysis {}: {}", analysisId, e.getMessage(), e);
            return BottleneckResponse.builder()
                    .summary(BottleneckSummary.empty())
                    .prBottlenecks(List.of())
                    .commitBottlenecks(List.of())
                    .okStatuses(List.of())
                    .errorMessage(e.getMessage() != null ? e.getMessage() : "Bottleneck detection failed")
                    .build();
        }
    }

    /**
     * Önceki dönem (aynı uzunlukta, mevcut dönemden hemen önce) için saklanan sonuçları okuyup
     * response'a previousSummary ve previousPeriodLabel ekler. Önceki dönem için detection çalıştırılmaz.
     */
    private void attachPreviousPeriodIfAvailable(UUID analysisId, LocalDate startDate, LocalDate endDate, BottleneckResponse response) {
        long periodDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (periodDays <= 0) return;
        LocalDate previousEnd = startDate.minusDays(1);
        LocalDate previousStart = previousEnd.minusDays(periodDays - 1);
        var prevRangeStart = previousStart.atStartOfDay().toInstant(ZoneOffset.UTC);
        var prevRangeEnd = previousEnd.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var previousFromStorage = bottleneckResultPersistenceService.getResults(analysisId, prevRangeStart, prevRangeEnd);
        if (!previousFromStorage.isEmpty()) {
            BottleneckResponse prevResponse = responseConverter.convert(previousFromStorage);
            response.setPreviousSummary(prevResponse.getSummary());
            response.setPreviousPeriodLabel("önceki " + periodDays + " gün");
        }
    }
}
