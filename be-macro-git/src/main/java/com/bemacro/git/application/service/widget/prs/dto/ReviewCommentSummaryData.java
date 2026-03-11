package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Review Comment Summary widget.
 * Shows summary of review comment activity and author response times.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewCommentSummaryData implements WidgetData {

    // Comment counts
    private int totalComments;
    private double avgCommentsPerPr;

    // PRs with substantive comments (non-empty body)
    private int prsWithComments;
    private double commentCoverage; // % of PRs with at least one comment

    // Comment depth (reviews with body text)
    private int substantiveComments; // Comments with non-empty body
    private double substantiveRate;  // % of comments that are substantive

    // Trend data
    private List<Integer> commentTrend; // Mini sparkline data (daily/weekly counts)
    private TrendDirection trend;
    private Double changePercentage; // vs previous period

    // Benchmark
    private double benchmarkCommentsPerPr; // Good: 2-5 comments/PR

    // Health indicator
    private String healthStatus; // GOOD, WARNING, CRITICAL
}
