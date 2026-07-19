package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.exception.CommitAnalysisException;
import com.bemacro.git.domain.exception.CommitNotFoundException;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.FileAnalysisFailure;
import com.bemacro.git.domain.valueobject.constants.ChangeType;
import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import com.bemacro.git.infrastructure.adapter.jgit.parser.BlameExtractor;
import com.bemacro.git.infrastructure.adapter.jgit.parser.BlameResultCache;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.EditList;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.patch.FileHeader;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.AbbreviatedObjectId;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.util.io.DisabledOutputStream;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Analyzes Git commits with deep blame analysis.
 * Orchestrates commit analysis workflow by delegating to specialized parsers.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitAnalyzer {

    private final BlameExtractor blameExtractor;
    private final JGitConfiguration jGitConfiguration;

    /**
     * Result of a full commit analysis: the parsed commit plus any file-level
     * failures that occurred while building its file changes. A non-empty
     * {@code fileFailures} list does NOT mean the commit itself failed — it means
     * one or more file diffs could not be analyzed and were dropped from
     * {@code commit.getFileChanges()}.
     */
    public record CommitAnalysisResult(Commit commit, List<FileAnalysisFailure> fileFailures) {
    }

    /**
     * Result of analyzing all file changes for a commit: the successfully analyzed
     * file changes, plus a record of every file (or diff-discovery step) that failed.
     */
    private record FileChangesResult(List<FileChange> fileChanges, List<FileAnalysisFailure> failures) {
    }

    /**
     * Discovers all commits within a date range.
     *
     * @param repositoryPath local path to cloned repository
     * @param startDate      start of collection period
     * @param endDate        end of collection period
     * @return list of commit SHAs in date range
     */
    public List<String> discoverCommitsByDateRange(Repository repository,
            Instant startDate,
            Instant endDate) {
        List<String> discoveredShas = new ArrayList<>();

        log.info("Discovering commits: path={}, from={}, to={}", repository.getDirectory(), startDate, endDate);

        try (Git git = new Git(repository);
                RevWalk revWalk = new RevWalk(git.getRepository())) {

            // Mark all branches
            var branches = git.branchList()
                    .setListMode(org.eclipse.jgit.api.ListBranchCommand.ListMode.ALL)
                    .call();

            for (var branch : branches) {
                try {
                    RevCommit commit = revWalk.parseCommit(branch.getObjectId());
                    revWalk.markStart(commit);
                } catch (IOException e) {
                    log.warn("Failed to parse branch: {}", branch.getName());
                }
            }

            // Filter by date range
            long startEpoch = startDate.getEpochSecond();
            long endEpoch = endDate.getEpochSecond();

            for (RevCommit revCommit : revWalk) {
                long commitTime = revCommit.getCommitTime();
                if (commitTime >= startEpoch && commitTime <= endEpoch) {
                    discoveredShas.add(revCommit.getName());
                }
            }

            log.info("Discovered {} commits in date range", discoveredShas.size());
            return discoveredShas;

        } catch (IOException | GitAPIException e) {
            log.error("Commit discovery failed: {}", repository.getDirectory(), e);
            throw new CommitAnalysisException("discovery", "Failed to discover commits", e);
        }
    }

    /**
     * Analyzes a single commit with file changes and blame data.
     *
     * @param repository         JGit repository instance
     * @param repositoryFullName full repository name (e.g., "owner/repo")
     * @param repositoryUrl      original repository URL
     * @param commitSha          commit SHA to analyze
     * @param datasourceId       datasource this commit belongs to
     * @param analysisId         analysis this commit belongs to
     * @param blameCache         session-scoped blame result cache
     * @return analyzed commit with metadata and file changes, plus any file-level failures
     */
    public CommitAnalysisResult analyzeCommit(Repository repository,
            String repositoryFullName,
            String repositoryUrl,
            String commitSha,
            UUID datasourceId,
            UUID analysisId,
            BlameResultCache blameCache) {

        try (Git git = new Git(repository);
                RevWalk revWalk = new RevWalk(repository)) {

            ObjectId commitId = repository.resolve(commitSha);
            if (commitId == null) {
                throw new CommitNotFoundException(commitSha);
            }

            RevCommit revCommit = revWalk.parseCommit(commitId);

            Commit commit = parseCommitMetadata(revCommit, repositoryFullName, repositoryUrl, datasourceId, analysisId);
            FileChangesResult fileChangesResult = analyzeFileChanges(git, repository, commitSha, blameCache);

            commit.setFileChanges(fileChangesResult.fileChanges());

            log.debug("Analyzed: sha={}, files={}, fileFailures={}", commitSha,
                    fileChangesResult.fileChanges().size(), fileChangesResult.failures().size());

            return new CommitAnalysisResult(commit, fileChangesResult.failures());

        } catch (IOException e) {
            log.error("Commit analysis failed: {}", commitSha, e);
            throw new CommitAnalysisException(commitSha, "Failed to analyze commit", e);
        }
    }

    /**
     * Analyzes only commit metadata without file changes.
     * Used as fallback when file/blame analysis fails.
     * This ensures we still capture the commit even if blame extraction has issues.
     *
     * @param repository         JGit repository instance
     * @param repositoryFullName full repository name (e.g., "owner/repo")
     * @param repositoryUrl      original repository URL
     * @param commitSha          commit SHA to analyze
     * @param datasourceId       datasource this commit belongs to
     * @param analysisId         analysis this commit belongs to
     * @return commit with metadata only (empty file changes)
     */
    public Commit analyzeCommitMetadataOnly(Repository repository,
            String repositoryFullName,
            String repositoryUrl,
            String commitSha,
            UUID datasourceId,
            UUID analysisId) {

        try (RevWalk revWalk = new RevWalk(repository)) {

            ObjectId commitId = repository.resolve(commitSha);
            if (commitId == null) {
                throw new CommitNotFoundException(commitSha);
            }

            RevCommit revCommit = revWalk.parseCommit(commitId);

            Commit commit = parseCommitMetadata(revCommit, repositoryFullName, repositoryUrl, datasourceId, analysisId);
            commit.setFileChanges(new ArrayList<>()); // Empty file changes

            log.debug("Analyzed metadata only: sha={}", commitSha);

            return commit;

        } catch (IOException e) {
            log.error("Commit metadata analysis failed: {}", commitSha, e);
            throw new CommitAnalysisException(commitSha, "Failed to analyze commit metadata", e);
        }
    }

    /**
     * Parses commit metadata from RevCommit.
     */
    private Commit parseCommitMetadata(RevCommit revCommit, String repositoryFullName, String repositoryUrl,
            UUID datasourceId, UUID analysisId) {
        Contributor author = toContributor(revCommit.getAuthorIdent());
        Contributor committer = toContributor(revCommit.getCommitterIdent());

        Set<String> parentShas = new HashSet<>();
        for (RevCommit parent : revCommit.getParents()) {
            parentShas.add(parent.getName());
        }

        Commit commit = Commit.builder()
                .developmentAnalysisId(analysisId)
                .repositoryFullName(repositoryFullName)
                .author(author)
                .committer(committer)
                .message(revCommit.getFullMessage())
                .authorDate(Instant.ofEpochSecond(revCommit.getCommitTime()))
                .committerDate(Instant.ofEpochSecond(revCommit.getCommitTime()))
                .parentShas(parentShas)
                .isMergeCommit(revCommit.getParentCount() > 1)
                .isRevertCommit(detectRevert(revCommit))
                .webUrl(repositoryUrl != null ? sanitizeRepoUrl(repositoryUrl) + "/commit/" + revCommit.getName() : null)
                .fileChanges(new ArrayList<>())
                .build();

        commit.setId(CommitSha.of(revCommit.getName()));

        return commit;
    }

    /**
     * Analyzes file changes in a commit.
     * Supports both regular commits (with parents) and initial commits (no
     * parents).
     *
     * For initial commits, we compare against an empty tree to get all files as
     * ADD.
     */
    private FileChangesResult analyzeFileChanges(Git git, Repository repository, String commitSha,
            BlameResultCache blameCache) {
        List<FileAnalysisFailure> failures = new ArrayList<>();

        try (RevWalk revWalk = new RevWalk(repository)) {

            ObjectId commitId = repository.resolve(commitSha);
            RevCommit commit = revWalk.parseCommit(commitId);

            List<DiffEntry> diffs;
            String parentCommitSha = null;

            if (commit.getParentCount() == 0) {
                // Initial commit: compare against empty tree
                log.debug("Analyzing initial commit (no parents): {}", commitSha);
                diffs = getInitialCommitDiffs(repository, commit);
            } else {
                // Regular commit: compare against first parent
                RevCommit parentCommit = revWalk.parseCommit(commit.getParent(0));
                parentCommitSha = parentCommit.getName();
                diffs = getDiffEntries(repository, parentCommit, commit);
            }

            log.debug("Found {} file changes in commit {}", diffs.size(), commitSha);

            final String finalParentSha = parentCommitSha;
            List<FileChange> fileChanges = diffs.stream()
                    .map(diff -> analyzeFileDiff(git, repository, commitSha, finalParentSha, diff, failures,
                            blameCache))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));

            return new FileChangesResult(fileChanges, failures);

        } catch (IOException e) {
            // Diff discovery itself failed (before any individual file could be identified).
            // Previously this silently returned an empty list; now the failure is recorded
            // so the caller can count it instead of losing it.
            FailureClassification classification = GitFailureClassifier.classify(e);
            log.error("Failed to analyze file changes: {} [{}]", commitSha, classification, e);
            failures.add(new FileAnalysisFailure("<diff-discovery>", classification, e.getMessage()));
            return new FileChangesResult(new ArrayList<>(), failures);
        }
    }

    /**
     * Gets diff entries for initial commit by comparing against empty tree.
     */
    private List<DiffEntry> getInitialCommitDiffs(Repository repository, RevCommit commit) throws IOException {
        try (DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE);
                ObjectReader reader = repository.newObjectReader()) {

            diffFormatter.setRepository(repository);
            diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);
            diffFormatter.setDetectRenames(true);

            RevTree commitTree = commit.getTree();

            CanonicalTreeParser commitTreeParser = new CanonicalTreeParser();
            commitTreeParser.reset(reader, commitTree);

            // Empty tree parser for comparison (initial commit has no parent)
            CanonicalTreeParser emptyTreeParser = new CanonicalTreeParser();

            return diffFormatter.scan(emptyTreeParser, commitTreeParser);
        }
    }

    /**
     * Gets diff entries between parent and current commit.
     */
    private List<DiffEntry> getDiffEntries(Repository repository,
            RevCommit parentCommit,
            RevCommit commit) throws IOException {
        try (DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE);
                ObjectReader reader = repository.newObjectReader()) {

            diffFormatter.setRepository(repository);
            diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);
            diffFormatter.setDetectRenames(true);

            RevTree parentTree = parentCommit.getTree();
            RevTree commitTree = commit.getTree();

            CanonicalTreeParser parentTreeParser = new CanonicalTreeParser();
            parentTreeParser.reset(reader, parentTree);

            CanonicalTreeParser commitTreeParser = new CanonicalTreeParser();
            commitTreeParser.reset(reader, commitTree);

            return diffFormatter.scan(parentTreeParser, commitTreeParser);
        }
    }

    /**
     * Computes the {@link EditList} for a single file diff, describing
     * line-level insertions, deletions, and replacements between parent and
     * current versions. Used by {@link BlameExtractor} to correctly map
     * current line indices to parent line indices.
     *
     * @return the EditList, or null if it cannot be computed
     */
    private EditList computeEditList(Repository repository, DiffEntry diff) {
        try (DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE)) {
            diffFormatter.setRepository(repository);
            diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);
            FileHeader fileHeader = diffFormatter.toFileHeader(diff);
            return fileHeader.toEditList();
        } catch (IOException e) {
            log.warn("Failed to compute EditList for file: {}", diff.getNewPath(), e);
            return null;
        }
    }

    /**
     * Analyzes a single file diff with blame extraction.
     */
    private FileChange analyzeFileDiff(Git git,
            Repository repository,
            String commitSha,
            String parentCommitSha,
            DiffEntry diff,
            List<FileAnalysisFailure> failures,
            BlameResultCache blameCache) {
        String filePath = getRelevantFilePath(diff);
        ChangeType changeType = mapChangeType(diff.getChangeType());

        long maxFileSizeBytes = jGitConfiguration.getMaxFileSizeMB() * 1024L * 1024L;
        if (isFileSizeExceedingLimit(repository, diff, maxFileSizeBytes, filePath, failures)) {
            return FileChange.builder()
                    .commitSha(commitSha)
                    .filePath(filePath)
                    .changeType(changeType)
                    .changedLines(new ArrayList<>())
                    .build();
        }

        try {
            EditList edits = null;
            if (changeType != ChangeType.ADD && changeType != ChangeType.DELETE) {
                edits = computeEditList(repository, diff);
            }

            List<ChangedLine> changedLines = blameExtractor.extractChangedLines(
                    git,
                    repository,
                    commitSha,
                    parentCommitSha,
                    filePath,
                    changeType.name(),
                    edits,
                    blameCache);

            return FileChange.builder()
                    .commitSha(commitSha)
                    .filePath(filePath)
                    .changeType(changeType)
                    .changedLines(changedLines)
                    .build();

        } catch (RuntimeException e) {
            // The file change is dropped here (unchanged behavior), but the failure
            // is now recorded instead of silently vanishing — see FileAnalysisFailure.
            FailureClassification classification = GitFailureClassifier.classify(e);
            log.error("Failed to analyze file: {} [{}]", filePath, classification, e);
            failures.add(new FileAnalysisFailure(filePath, classification, e.getMessage()));
            return null;
        }
    }

    /**
     * Checks whether the blob(s) referenced by the diff exceed the configured
     * maximum file size. When exceeded, records a PERMANENT failure and returns
     * true so the caller skips blame. Uses {@code getObjectSize} which is an
     * O(1) metadata lookup and does NOT load blob content.
     *
     * Fail-open: if an object ID cannot be resolved (abbreviated/null), the size
     * check is skipped and false is returned so blame proceeds normally.
     */
    private boolean isFileSizeExceedingLimit(Repository repository, DiffEntry diff, long maxFileSizeBytes,
            String filePath, List<FileAnalysisFailure> failures) {
        DiffEntry.ChangeType changeType = diff.getChangeType();

        long checkedSize = -1;
        if (changeType == DiffEntry.ChangeType.DELETE) {
            checkedSize = resolveBlobSize(repository, diff.getOldId());
        } else if (changeType == DiffEntry.ChangeType.ADD) {
            checkedSize = resolveBlobSize(repository, diff.getNewId());
        } else {
            long oldSize = resolveBlobSize(repository, diff.getOldId());
            long newSize = resolveBlobSize(repository, diff.getNewId());
            checkedSize = Math.max(oldSize, newSize);
        }

        if (checkedSize < 0) {
            return false;
        }

        if (checkedSize > maxFileSizeBytes) {
            long sizeMb = checkedSize / (1024L * 1024L);
            long limitMb = maxFileSizeBytes / (1024L * 1024L);
            log.warn("Skipping blame for file {} (size {} MB exceeds limit {} MB)", filePath, sizeMb, limitMb);
            failures.add(new FileAnalysisFailure(filePath, FailureClassification.PERMANENT,
                    "File too large: " + sizeMb + " MB (limit " + limitMb + " MB)"));
            return true;
        }

        return false;
    }

    /**
     * Resolves the blob size for an abbreviated object ID via an O(1) metadata
     * lookup. Returns -1 when the ID is null/abbreviated (fail-open).
     */
    private long resolveBlobSize(Repository repository, AbbreviatedObjectId abbreviatedId) {
        if (abbreviatedId == null) {
            return -1;
        }
        ObjectId fullId = abbreviatedId.toObjectId();
        if (fullId == null) {
            return -1;
        }
        try (ObjectReader reader = repository.newObjectReader()) {
            return reader.getObjectSize(fullId, Constants.OBJ_BLOB);
        } catch (IOException e) {
            log.debug("Could not resolve blob size for {}, skipping size check", fullId);
            return -1;
        }
    }

    /**
     * Returns relevant file path from diff entry.
     */
    String getRelevantFilePath(DiffEntry diff) {
        return diff.getChangeType() == DiffEntry.ChangeType.DELETE
                ? diff.getOldPath()
                : diff.getNewPath();
    }

    /**
     * Maps JGit ChangeType to domain ChangeType.
     */
    ChangeType mapChangeType(DiffEntry.ChangeType jgitType) {
        return switch (jgitType) {
            case ADD -> ChangeType.ADD;
            case MODIFY -> ChangeType.MODIFY;
            case DELETE -> ChangeType.DELETE;
            case RENAME -> ChangeType.RENAME;
            case COPY -> ChangeType.COPY;
        };
    }

    /**
     * Detects if commit is a revert.
     */
    boolean detectRevert(RevCommit commit) {
        String message = commit.getFullMessage();
        return message != null && message.toLowerCase().startsWith("revert ");
    }

    /**
     * Converts JGit PersonIdent to domain Contributor.
     */
    private Contributor toContributor(PersonIdent personIdent) {
        return new Contributor(personIdent.getName(), personIdent.getEmailAddress());
    }

    /**
     * Sanitizes repository URL by removing .git suffix if present.
     * Example: "https://github.com/owner/repo.git" -> "https://github.com/owner/repo"
     */
    String sanitizeRepoUrl(String url) {
        if (url == null) {
            return null;
        }
        if (url.endsWith(".git")) {
            return url.substring(0, url.length() - 4);
        }
        return url;
    }
}
