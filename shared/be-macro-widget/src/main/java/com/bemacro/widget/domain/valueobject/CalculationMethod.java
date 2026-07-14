package com.bemacro.widget.domain.valueobject;

/**
 * Standard statistical methods available in the library.
 * Can be used in requests to specify how data should be aggregated.
 */
public enum CalculationMethod {
    MEAN,
    MEDIAN,
    WEIGHTED_AVERAGE,
    PERCENTILE,
    SUM,
    COUNT
}
