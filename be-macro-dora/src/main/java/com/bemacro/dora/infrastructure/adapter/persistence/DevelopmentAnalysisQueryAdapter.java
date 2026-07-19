package com.bemacro.dora.infrastructure.adapter.persistence;

import com.bemacro.dora.application.port.output.DevelopmentAnalysisQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import org.apache.commons.collections4.CollectionUtils;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

/**
 * Adapter that queries the git module's commits and pull_requests tables directly.
 * Uses native SQL to avoid coupling with the git module's JPA entities.
 */
@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisQueryAdapter implements DevelopmentAnalysisQueryPort {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Override
    public Optional<CommitBasicInfo> findCommitBySha(List<UUID> analysisIds, String commitSha) {
        if (CollectionUtils.isEmpty(analysisIds) || Objects.isNull(commitSha)) {
            return Optional.empty();
        }

        String sql = """
            SELECT sha, author_date, repository_full_name
            FROM commits
            WHERE development_analysis_id IN (:analysisIds)
              AND sha = :commitSha
            LIMIT 1
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("analysisIds", analysisIds)
                .addValue("commitSha", commitSha);

        List<CommitBasicInfo> results = jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new CommitBasicInfo(
                        rs.getString("sha"),
                        toInstant(rs.getTimestamp("author_date")),
                        rs.getString("repository_full_name")
                ));

        return results.isEmpty() ? Optional.empty() : Optional.of(results.getFirst());
    }

    @Override
    public List<CommitBasicInfo> findCommitsByShas(List<UUID> analysisIds, Set<String> commitShas) {
        if (CollectionUtils.isEmpty(analysisIds) || CollectionUtils.isEmpty(commitShas)) {
            return List.of();
        }

        String sql = """
            SELECT sha, author_date, repository_full_name
            FROM commits
            WHERE development_analysis_id IN (:analysisIds)
              AND sha IN (:commitShas)
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("analysisIds", analysisIds)
                .addValue("commitShas", commitShas);

        return jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new CommitBasicInfo(
                        rs.getString("sha"),
                        toInstant(rs.getTimestamp("author_date")),
                        rs.getString("repository_full_name")
                ));
    }

    @Override
    public Optional<PullRequestBasicInfo> findPrByMergeCommitSha(List<UUID> analysisIds, String mergeCommitSha) {
        if (CollectionUtils.isEmpty(analysisIds) || Objects.isNull(mergeCommitSha)) {
            return Optional.empty();
        }

        String sql = """
            SELECT id, title, created_at, merged_at,
                   cycle_time_coding_minutes, cycle_time_pickup_minutes,
                   cycle_time_review_minutes, cycle_time_merge_minutes
            FROM pull_requests
            WHERE development_analysis_id IN (:analysisIds)
              AND merge_commit_sha = :mergeCommitSha
            LIMIT 1
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("analysisIds", analysisIds)
                .addValue("mergeCommitSha", mergeCommitSha);

        List<PullRequestBasicInfo> results = jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new PullRequestBasicInfo(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("title"),
                        toInstant(rs.getTimestamp("created_at")),
                        toInstant(rs.getTimestamp("merged_at")),
                        getLongOrNull(rs, "cycle_time_coding_minutes"),
                        getLongOrNull(rs, "cycle_time_pickup_minutes"),
                        getLongOrNull(rs, "cycle_time_review_minutes"),
                        getLongOrNull(rs, "cycle_time_merge_minutes")
                ));

        return results.isEmpty() ? Optional.empty() : Optional.of(results.getFirst());
    }

    private Instant toInstant(Timestamp timestamp) {
        return Objects.nonNull(timestamp) ? timestamp.toInstant() : null;
    }

    private Long getLongOrNull(java.sql.ResultSet rs, String columnName) throws java.sql.SQLException {
        long value = rs.getLong(columnName);
        return rs.wasNull() ? null : value;
    }
}
