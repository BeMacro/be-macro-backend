package com.bemacro.dora.application.port.output;

import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;

import java.util.List;
import java.util.UUID;

public interface DoraAnalysisDevelopmentLinkRepository {

    List<DoraAnalysisDevelopmentLink> findByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisIdAndDevelopmentAnalysisId(UUID doraAnalysisId, UUID developmentAnalysisId);

    DoraAnalysisDevelopmentLink save(DoraAnalysisDevelopmentLink link);

    List<DoraAnalysisDevelopmentLink> saveAll(List<DoraAnalysisDevelopmentLink> links);
}