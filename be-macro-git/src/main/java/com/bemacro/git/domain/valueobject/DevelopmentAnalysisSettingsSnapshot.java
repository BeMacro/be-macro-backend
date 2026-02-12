package com.bemacro.git.domain.valueobject;

import lombok.Builder;

/**
 * Development Analysis'ta kayıtlı ayarların hesaplamada kullanılan düz görünümü.
 * Kaynak: sadece analiz tablosu. Varsayılan değerler Global ekranında gösterilir ve migration ile kaydedilir.
 *
 * @author Omer Karabas
 */
@Builder
public record DevelopmentAnalysisSettingsSnapshot(
        int churnThresholdDays,
        double newWorkMultiplier,
        double refactorMultiplier,
        double churnMultiplier,
        double helpOthersMultiplier,
        double additionMultiplier,
        double deletionMultiplier,
        int smallPrLines,
        int mediumPrMaxLines,
        int largePrLines,
        int firstReviewTargetHours,
        int mergeTimeTargetHours,
        boolean includeDraftPrs,
        boolean includeClosedPrs,
        String excludedExtensions,
        String excludedPaths,
        int maxFileSizeKb,
        int maxLinesPerFile,
        boolean excludeMergeCommits,
        boolean excludeBotCommits,
        String botPatterns,
        boolean schedulerEnabled,
        int fetchIntervalMinutes,
        int reanalysisIntervalHours,
        int initialSyncDays,
        int inactiveThresholdDays,
        int maxRetries,
        long retryDelayMs,
        int maxCommitsPerRun,
        int batchSize
) {}
