package com.bemacro.widget.application.dto.response;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A generic value wrapper that includes comparison data.
 * Can be used in Scorecards, Table cells, or any other widget that needs to show progress.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComparisonValue {

    private Object current;            // The main value to display
    private Object previous;           // The baseline value (optional)

    private Double changePercentage;   // The calculated % difference
    private TrendDirection direction;  // INCREASED, DECREASED, STABLE
}
