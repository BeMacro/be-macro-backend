package com.bemacro.git.application.dto;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.valueobject.FileAnalysisFailure;

import java.util.List;

/**
 * Result of a full commit analysis: the parsed commit plus any file-level
 * failures that occurred while building its file changes. A non-empty
 * {@code fileFailures} list does NOT mean the commit itself failed — it means
 * one or more file diffs could not be analyzed and were dropped from
 * {@code commit.getFileChanges()}.
 */
public record CommitAnalysisResult(Commit commit, List<FileAnalysisFailure> fileFailures) {
}