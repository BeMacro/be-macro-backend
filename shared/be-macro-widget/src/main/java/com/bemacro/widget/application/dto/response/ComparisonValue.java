package com.bemacro.widget.application.dto.response;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Value;

/**
 * A generic value wrapper that includes comparison data.
 * Can be used in Scorecards, Table cells, or any other widget that needs to show progress.
 */
@Value
@Builder
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ComparisonValue {

    private Object current;
    private Object previous;

    private Double changePercentage;
    private TrendDirection direction;  // INCREASED, DECREASED, STABLE
}
