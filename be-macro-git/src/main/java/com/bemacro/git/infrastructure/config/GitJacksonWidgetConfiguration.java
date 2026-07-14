package com.bemacro.git.infrastructure.config;

import com.bemacro.git.application.dto.CollabCrossTeamData;
import com.bemacro.git.application.dto.CollabKnowledgeDistributionData;
import com.bemacro.git.application.dto.CollabNetworkData;
import com.bemacro.git.application.dto.CollabTopPairsData;
import com.bemacro.git.application.dto.CodeVolumeWidgetData;
import com.bemacro.git.application.dto.CycleTimeChartData;
import com.bemacro.git.application.dto.OpenPrsSummaryData;
import com.bemacro.git.application.dto.PrActivityTrendData;
import com.bemacro.git.application.dto.PrSizeDistributionData;
import com.bemacro.git.application.dto.ReviewCommentSummaryData;
import com.bemacro.git.application.dto.ReviewFirstPassData;
import com.bemacro.git.application.dto.ReviewParticipationData;
import com.bemacro.git.application.dto.ReviewQualityScoreData;
import com.bemacro.git.application.dto.ReviewTurnaroundTrendData;
import com.bemacro.git.application.dto.ReviewWorkloadData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GitJacksonWidgetConfiguration {

    private final ObjectMapper objectMapper;

    public GitJacksonWidgetConfiguration(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void registerWidgetDataSubtypes() {
        objectMapper.registerSubtypes(
                // Commit widgets
                new NamedType(CodeVolumeWidgetData.class, "CODE_VOLUME"),
                // PR widgets
                new NamedType(CycleTimeChartData.class, "CYCLE_TIME_CHART"),
                new NamedType(PrSizeDistributionData.class, "PR_SIZE_DISTRIBUTION"),
                new NamedType(PrActivityTrendData.class, "PR_ACTIVITY_TREND"),
                new NamedType(OpenPrsSummaryData.class, "OPEN_PRS_SUMMARY"),
                // Review widgets
                new NamedType(ReviewWorkloadData.class, "REVIEW_WORKLOAD"),
                new NamedType(ReviewTurnaroundTrendData.class, "REVIEW_TURNAROUND_TREND"),
                new NamedType(ReviewFirstPassData.class, "REVIEW_FIRST_PASS"),
                new NamedType(ReviewCommentSummaryData.class, "REVIEW_COMMENT_SUMMARY"),
                new NamedType(ReviewQualityScoreData.class, "REVIEW_QUALITY_SCORE"),
                new NamedType(ReviewParticipationData.class, "REVIEW_PARTICIPATION"),
                // Collaboration widgets
                new NamedType(CollabNetworkData.class, "COLLAB_NETWORK"),
                new NamedType(CollabTopPairsData.class, "COLLAB_TOP_PAIRS"),
                new NamedType(CollabKnowledgeDistributionData.class, "COLLAB_KNOWLEDGE_DISTRIBUTION"),
                new NamedType(CollabCrossTeamData.class, "COLLAB_CROSS_TEAM")
        );
    }
}
