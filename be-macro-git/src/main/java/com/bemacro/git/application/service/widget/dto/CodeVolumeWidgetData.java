package com.bemacro.git.application.service.widget.dto;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeVolumeWidgetData implements WidgetData {
    private long totalPrs;
    private long totalCommits;
    private long totalLinesChanged;

    private long newWorkLines;
    private long churnLines;
    private long legacyRefactorLines;
    private long helpOthersLines;

    private double newWorkRatio;
    private double churnRatio;
    private double legacyRefactorRatio;
    private double helpOthersRatio;
}
