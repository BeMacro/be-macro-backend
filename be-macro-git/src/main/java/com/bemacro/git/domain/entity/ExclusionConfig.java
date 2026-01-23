package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Embeddable configuration for file and commit exclusions in
 * DevelopmentAnalysis.
 * All fields are nullable - null values inherit from GlobalAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExclusionConfig {

    // ============ FILE EXTENSION EXCLUSIONS ============

    /**
     * Comma-separated list of file extensions to exclude.
     * Example: ".min.js,.lock,.svg,.png,.jpg,.gif,.ico,.woff,.woff2,.ttf,.eot"
     * Default: common binary and generated file extensions
     */
    @Column(name = "excluded_extensions", length = 1000)
    private String excludedExtensions;

    // ============ PATH EXCLUSIONS ============

    /**
     * Comma-separated list of paths/patterns to exclude.
     * Example: "node_modules/,vendor/,dist/,build/,.git/,__pycache__/"
     * Default: common dependency and build directories
     */
    @Column(name = "excluded_paths", length = 2000)
    private String excludedPaths;

    // ============ FILE SIZE LIMITS ============

    /**
     * Maximum file size in KB to include in analysis.
     * Files larger than this are excluded.
     * Default: 1024 KB (1 MB)
     */
    @Column(name = "max_file_size_kb")
    private Integer maxFileSizeKb;

    /**
     * Maximum lines per file to include in analysis.
     * Files with more lines are excluded.
     * Default: 10000 lines
     */
    @Column(name = "max_lines_per_file")
    private Integer maxLinesPerFile;

    // ============ COMMIT EXCLUSIONS ============

    /**
     * Exclude merge commits from analysis.
     * Default: true (merge commits often duplicate work)
     */
    @Column(name = "exclude_merge_commits")
    private Boolean excludeMergeCommits;

    /**
     * Exclude bot/automated commits from analysis.
     * Default: true
     */
    @Column(name = "exclude_bot_commits")
    private Boolean excludeBotCommits;

    /**
     * Comma-separated list of bot name patterns.
     * Commits by authors matching these patterns are excluded.
     * Example: "dependabot,renovate,github-actions,semantic-release"
     * Default: common CI/CD bot patterns
     */
    @Column(name = "bot_patterns", length = 500)
    private String botPatterns;

    // ============ UTILITY METHODS ============

    /**
     * Checks if any setting is overridden (non-null).
     */
    public boolean hasOverrides() {
        return excludedExtensions != null
                || excludedPaths != null
                || maxFileSizeKb != null
                || maxLinesPerFile != null
                || excludeMergeCommits != null
                || excludeBotCommits != null
                || botPatterns != null;
    }

    /**
     * Creates empty config (all nulls - full inheritance).
     */
    public static ExclusionConfig empty() {
        return new ExclusionConfig();
    }

    /**
     * Creates default config with standard exclusions.
     */
    public static ExclusionConfig defaults() {
        return ExclusionConfig.builder()
                .excludedExtensions(
                        ".min.js,.min.css,.lock,.svg,.png,.jpg,.jpeg,.gif,.ico,.woff,.woff2,.ttf,.eot,.map,.pdf")
                .excludedPaths(
                        "node_modules/,vendor/,dist/,build/,.git/,__pycache__/,.idea/,.vscode/,target/,bin/,obj/")
                .maxFileSizeKb(1024)
                .maxLinesPerFile(10000)
                .excludeMergeCommits(false)
                .excludeBotCommits(true)
                .botPatterns("dependabot,renovate,github-actions,semantic-release,snyk-bot,greenkeeper")
                .build();
    }

    /**
     * Parses excluded extensions into array.
     */
    public String[] getExcludedExtensionsArray() {
        if (excludedExtensions == null || excludedExtensions.isBlank()) {
            return new String[0];
        }
        return excludedExtensions.split(",");
    }

    /**
     * Parses excluded paths into array.
     */
    public String[] getExcludedPathsArray() {
        if (excludedPaths == null || excludedPaths.isBlank()) {
            return new String[0];
        }
        return excludedPaths.split(",");
    }

    /**
     * Parses bot patterns into array.
     */
    public String[] getBotPatternsArray() {
        if (botPatterns == null || botPatterns.isBlank()) {
            return new String[0];
        }
        return botPatterns.split(",");
    }

    /**
     * Checks if a file path should be excluded.
     */
    public boolean shouldExcludeFile(String filePath) {
        if (filePath == null)
            return true;

        // Check extensions
        for (String ext : getExcludedExtensionsArray()) {
            if (filePath.endsWith(ext.trim())) {
                return true;
            }
        }

        // Check paths
        for (String path : getExcludedPathsArray()) {
            if (filePath.contains(path.trim())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Checks if an author should be excluded as bot.
     */
    public boolean shouldExcludeAuthor(String authorName) {
        if (authorName == null || !Boolean.TRUE.equals(excludeBotCommits)) {
            return false;
        }

        String lowerAuthor = authorName.toLowerCase();
        for (String pattern : getBotPatternsArray()) {
            if (lowerAuthor.contains(pattern.trim().toLowerCase())) {
                return true;
            }
        }

        return false;
    }
}
