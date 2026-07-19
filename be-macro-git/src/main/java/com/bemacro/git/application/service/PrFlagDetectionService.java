package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Service for detecting PR-level flags (Quick Fix, Merge Conflict).
 * Called during PR sync from GitHub/GitLab API.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrFlagDetectionService {

    /**
     * Sets PR-level flags: Quick Fix (from title pattern) and conflict flag (from integration).
     *
     * @param pr              The pull request to update
     * @param hasConflicts    Whether the PR had merge conflicts (from integration API)
     * @param settings       Effective analysis settings (for quick-fix pattern)
     */
    public void detectPrFlags(
            PullRequest pr,
            Boolean hasConflicts,
            DevelopmentAnalysisSettingsSnapshot settings
    ) {
        if (Objects.nonNull(pr.getTitle())) {
            detectQuickFixPattern(pr, settings);
        }
        setConflictFlag(pr, hasConflicts);

        log.debug("Detected flags for PR {}: quickFix={}, conflicts={}",
                pr.getId(), pr.getIsQuickFix(), pr.getHasMergeConflicts());
    }

    /**
     * Quick Fix Pattern Detection.
     * Matches regex patterns against PR title.
     */
    private static final String DEFAULT_QUICK_FIX_PATTERNS = "fix,hotfix,bugfix,patch";

    private void detectQuickFixPattern(PullRequest pr, DevelopmentAnalysisSettingsSnapshot settings) {
        String patternsCsv = DEFAULT_QUICK_FIX_PATTERNS;
        if (StringUtils.isBlank(patternsCsv)) {
            pr.setIsQuickFix(false);
            return;
        }

        boolean isQuickFix = detectQuickFixPattern(pr.getTitle(), patternsCsv);
        pr.setIsQuickFix(isQuickFix);

        if (isQuickFix) {
            String matchedPattern = findMatchedPattern(pr.getTitle(), patternsCsv);
            pr.setQuickFixPatternMatched(matchedPattern);
            log.info("Quick fix pattern matched for PR {}: {}", pr.getId(), matchedPattern);
        } else {
            pr.setQuickFixPatternMatched(null);
        }
    }

    /**
     * Quick Fix Pattern Detection.
     * Matches regex patterns against PR title.
     */
    private boolean detectQuickFixPattern(String title, String patternsCsv) {
        if (Objects.isNull(title) || Objects.isNull(patternsCsv)) {
            return false;
        }

        String[] patterns = patternsCsv.split(",");
        String titleLower = title.toLowerCase();

        for (String pattern : patterns) {
            try {
                Pattern regex = Pattern.compile(pattern.trim(), Pattern.CASE_INSENSITIVE);
                if (regex.matcher(title).find()) {
                    return true;
                }
            } catch (PatternSyntaxException e) {
                // Invalid regex, try literal match
                if (titleLower.contains(pattern.trim().toLowerCase())) {
                    return true;
                }
            }
        }

        return false;
    }

    private String findMatchedPattern(String title, String patternsCsv) {
        String[] patterns = patternsCsv.split(",");
        String titleLower = title.toLowerCase();

        for (String pattern : patterns) {
            String trimmed = pattern.trim();
            if (titleLower.contains(trimmed.toLowerCase())) {
                return trimmed;
            }
        }

        return null;
    }

    private void setConflictFlag(PullRequest pr, Boolean hasConflicts) {
        pr.setHasMergeConflicts(Boolean.TRUE.equals(hasConflicts));
        pr.setConflictsCheckedAt(Instant.now());
        if (Boolean.TRUE.equals(hasConflicts)) {
            log.warn("Merge conflicts flagged for PR {}", pr.getId());
        }
    }
}
