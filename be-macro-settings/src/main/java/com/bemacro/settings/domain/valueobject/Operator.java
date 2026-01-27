package com.bemacro.settings.domain.valueobject;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;

/**
 * Comparison operators for rule conditions.
 */
public enum Operator {
    GREATER_THAN(">"),
    GREATER_THAN_OR_EQUAL(">="),
    LESS_THAN("<"),
    LESS_THAN_OR_EQUAL("<="),
    EQUAL("=="),
    NOT_EQUAL("!=");

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean evaluate(double actual, double threshold) {
        return switch (this) {
            case GREATER_THAN -> actual > threshold;
            case GREATER_THAN_OR_EQUAL -> actual >= threshold;
            case LESS_THAN -> actual < threshold;
            case LESS_THAN_OR_EQUAL -> actual <= threshold;
            case EQUAL -> actual == threshold;
            case NOT_EQUAL -> actual != threshold;
        };
    }

    public static Operator fromSymbol(String symbol) {
        for (Operator op : values()) {
            if (op.symbol.equals(symbol)) {
                return op;
            }
        }
        Assert.requireState(false, ErrorCode.BAD_REQUEST, "error.unknownOperator", symbol);
        return null; // Unreachable, but required by compiler
    }
}
