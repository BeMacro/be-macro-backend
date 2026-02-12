package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Development Analysis ayarları: analiz kaydından okunur (Global ile merge yok).
 * Global tek başına {@link com.bemacro.git.application.port.input.DevelopmentSettingsUseCase#getGlobalSettings()} ile kullanılır.
 */
@Service
@RequiredArgsConstructor
public class DevelopmentAnalysisSettingsService {

    private final GlobalDevelopmentAnalysisSettingsRepository globalRepository;
    private final DevelopmentAnalysisRepository analysisRepository;

    /**
     * Bu analizin ayarları (hesaplamada kullanılan formatta). Analiz tablosundan okunur.
     * Settings/exclusion/scheduler null ise global (migration ile setlenen varsayılanlar) kullanılır.
     */
    @Transactional(readOnly = true)
    public DevelopmentAnalysisSettingsSnapshot getSettings(UUID analysisId) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
        if (analysis.getSettings() == null || analysis.getExclusionConfig() == null || analysis.getSchedulerConfig() == null) {
            return globalRepository.find()
                    .orElseThrow(() -> new IllegalStateException("Global development settings not found."))
                    .toSettingsSnapshot();
        }
        return toSnapshot(analysis);
    }

    @Transactional(readOnly = true)
    public ExclusionConfig getExclusionConfigForDatasource(UUID datasourceId) {
        List<DevelopmentAnalysis> analyses = analysisRepository.findByDatasourceId(datasourceId);
        if (!analyses.isEmpty()) {
            ExclusionConfig config = analyses.get(0).getExclusionConfig();
            if (config != null) {
                return config;
            }
        }
        return globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."))
                .toExclusionConfig();
    }

    /**
     * Analiz entity → hesaplama DTO. Alanlar migration + Global/UI ile doldurulmuş olmalı; null ise net hata döner.
     */
    private static DevelopmentAnalysisSettingsSnapshot toSnapshot(DevelopmentAnalysis analysis) {
        AnalysisSettings s = analysis.getSettings();
        ExclusionConfig e = analysis.getExclusionConfig();
        SchedulerConfig sc = analysis.getSchedulerConfig();
        if (s == null) {
            throw new IllegalStateException("Analiz ayarları tanımlı değil. Lütfen analizi başlatırken ayarları kaydedin.");
        }
        if (e == null) {
            throw new IllegalStateException("Analiz dışlama ayarları tanımlı değil. Lütfen analizi başlatırken ayarları kaydedin.");
        }
        if (sc == null) {
            throw new IllegalStateException("Analiz zamanlayıcı ayarları tanımlı değil. Lütfen analizi başlatırken ayarları kaydedin.");
        }
        require("churnThresholdDays", s.getChurnThresholdDays());
        require("maxCommitsPerRun", s.getMaxCommitsPerRun());
        require("batchSize", s.getBatchSize());
        require("smallPrLines", s.getSmallPrLines());
        require("mediumPrMaxLines", s.getMediumPrMaxLines());
        require("largePrLines", s.getLargePrLines());
        require("firstReviewTargetHours", s.getFirstReviewTargetHours());
        require("mergeTimeTargetHours", s.getMergeTimeTargetHours());
        require("newWorkMultiplier", s.getNewWorkMultiplier());
        require("refactorMultiplier", s.getRefactorMultiplier());
        require("churnMultiplier", s.getChurnMultiplier());
        require("helpOthersMultiplier", s.getHelpOthersMultiplier());
        require("additionMultiplier", s.getAdditionMultiplier());
        require("deletionMultiplier", s.getDeletionMultiplier());
        require("includeDraftPrs", s.getIncludeDraftPrs());
        require("includeClosedPrs", s.getIncludeClosedPrs());
        require("excludedExtensions", e.getExcludedExtensions());
        require("excludedPaths", e.getExcludedPaths());
        require("maxFileSizeKb", e.getMaxFileSizeKb());
        require("maxLinesPerFile", e.getMaxLinesPerFile());
        require("excludeMergeCommits", e.getExcludeMergeCommits());
        require("excludeBotCommits", e.getExcludeBotCommits());
        require("botPatterns", e.getBotPatterns());
        require("schedulerEnabled", sc.getSchedulerEnabled());
        require("fetchIntervalMinutes", sc.getFetchIntervalMinutes());
        require("reanalysisIntervalHours", sc.getReanalysisIntervalHours());
        require("initialSyncDays", sc.getInitialSyncDays());
        require("inactiveThresholdDays", sc.getInactiveThresholdDays());
        require("maxRetries", sc.getMaxRetries());
        require("retryDelayMs", sc.getRetryDelayMs());

        return DevelopmentAnalysisSettingsSnapshot.builder()
                .churnThresholdDays(s.getChurnThresholdDays())
                .newWorkMultiplier(s.getNewWorkMultiplier())
                .refactorMultiplier(s.getRefactorMultiplier())
                .churnMultiplier(s.getChurnMultiplier())
                .helpOthersMultiplier(s.getHelpOthersMultiplier())
                .additionMultiplier(s.getAdditionMultiplier())
                .deletionMultiplier(s.getDeletionMultiplier())
                .smallPrLines(s.getSmallPrLines())
                .mediumPrMaxLines(s.getMediumPrMaxLines())
                .largePrLines(s.getLargePrLines())
                .firstReviewTargetHours(s.getFirstReviewTargetHours())
                .mergeTimeTargetHours(s.getMergeTimeTargetHours())
                .includeDraftPrs(Boolean.TRUE.equals(s.getIncludeDraftPrs()))
                .includeClosedPrs(Boolean.TRUE.equals(s.getIncludeClosedPrs()))
                .excludedExtensions(e.getExcludedExtensions())
                .excludedPaths(e.getExcludedPaths())
                .maxFileSizeKb(e.getMaxFileSizeKb())
                .maxLinesPerFile(e.getMaxLinesPerFile())
                .excludeMergeCommits(Boolean.TRUE.equals(e.getExcludeMergeCommits()))
                .excludeBotCommits(Boolean.TRUE.equals(e.getExcludeBotCommits()))
                .botPatterns(e.getBotPatterns())
                .schedulerEnabled(Boolean.TRUE.equals(sc.getSchedulerEnabled()))
                .fetchIntervalMinutes(sc.getFetchIntervalMinutes())
                .reanalysisIntervalHours(sc.getReanalysisIntervalHours())
                .initialSyncDays(sc.getInitialSyncDays())
                .inactiveThresholdDays(sc.getInactiveThresholdDays())
                .maxRetries(sc.getMaxRetries())
                .retryDelayMs(sc.getRetryDelayMs())
                .maxCommitsPerRun(s.getMaxCommitsPerRun())
                .batchSize(s.getBatchSize())
                .build();
    }

    private static void require(String fieldName, Object value) {
        if (value == null) {
            throw new IllegalStateException(
                    "Analiz ayarları eksik: '" + fieldName + "' tanımlı değil. " +
                    "Global ayarları kaydedin veya analizi güncelleyin.");
        }
    }
}
