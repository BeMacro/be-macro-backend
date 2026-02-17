package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.exception.CommitAnalysisException;
import com.bemacro.git.domain.exception.CommitNotFoundException;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.constants.ChangeType;
import com.bemacro.git.infrastructure.adapter.jgit.parser.BlameExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.RawTextComparator;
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

        } catch (Exception e) {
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
     * @return analyzed commit with metadata and file changes
     */
    public Commit analyzeCommit(Repository repository,
            String repositoryFullName,
            String repositoryUrl,
            String commitSha,
            UUID datasourceId,
            UUID analysisId) {

        try (Git git = new Git(repository);
                RevWalk revWalk = new RevWalk(repository)) {

            ObjectId commitId = repository.resolve(commitSha);
            if (commitId == null) {
                throw new CommitNotFoundException(commitSha);
            }

            RevCommit revCommit = revWalk.parseCommit(commitId);

            Commit commit = parseCommitMetadata(revCommit, repositoryFullName, repositoryUrl, datasourceId, analysisId);
            List<FileChange> fileChanges = analyzeFileChanges(git, repository, commitSha);

            commit.setFileChanges(fileChanges);

            log.debug("Analyzed: sha={}, files={}", commitSha, fileChanges.size());

            return commit;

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
    private List<FileChange> analyzeFileChanges(Git git, Repository repository, String commitSha) {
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
            return diffs.stream()
                    .map(diff -> analyzeFileDiff(git, repository, commitSha, finalParentSha, diff))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));

        } catch (IOException e) {
            log.error("Failed to analyze file changes: {}", commitSha, e);
            return new ArrayList<>();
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
     * Analyzes a single file diff with blame extraction.
     */
    private FileChange analyzeFileDiff(Git git,
            Repository repository,
            String commitSha,
            String parentCommitSha,
            DiffEntry diff) {
        String filePath = getRelevantFilePath(diff);
        ChangeType changeType = mapChangeType(diff.getChangeType());

        try {
            List<ChangedLine> changedLines = blameExtractor.extractChangedLines(
                    git,
                    repository,
                    commitSha,
                    parentCommitSha,
                    filePath,
                    changeType.name());

            return FileChange.builder()
                    .commitSha(commitSha)
                    .filePath(filePath)
                    .changeType(changeType)
                    .changedLines(changedLines)
                    .build();

        } catch (Exception e) {
            log.error("Failed to analyze file: {}", filePath, e);
            return null;
        }
    }

    /**
     * Returns relevant file path from diff entry.
     */
    private String getRelevantFilePath(DiffEntry diff) {
        return diff.getChangeType() == DiffEntry.ChangeType.DELETE
                ? diff.getOldPath()
                : diff.getNewPath();
    }

    /**
     * Maps JGit ChangeType to domain ChangeType.
     */
    private ChangeType mapChangeType(DiffEntry.ChangeType jgitType) {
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
    private boolean detectRevert(RevCommit commit) {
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
    private String sanitizeRepoUrl(String url) {
        if (url == null) {
            return null;
        }
        if (url.endsWith(".git")) {
            return url.substring(0, url.length() - 4);
        }
        return url;
    }
}
