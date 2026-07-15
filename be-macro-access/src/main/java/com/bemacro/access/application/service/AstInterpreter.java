package com.bemacro.access.application.service;

import com.bemacro.access.domain.valueobject.AstNode;
import com.bemacro.access.domain.valueobject.ConditionOperator;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.*;

@Component
@RequiredArgsConstructor
public class AstInterpreter {

    private static final long TIMEOUT_MS = 1000;

    private final ObjectMapper objectMapper;

    public boolean evaluate(String conditionTreeJson, Map<String, Object> context) {
        if (conditionTreeJson == null || conditionTreeJson.isBlank()) return true;

        AstNode root;
        try {
            root = objectMapper.readValue(conditionTreeJson, AstNode.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstJson");
        }

        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> future = executor.submit(() -> evaluateNode(root, context));
            return future.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astTimeout");
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astEvaluationFailed");
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean evaluateNode(AstNode node, Map<String, Object> context) {
        return switch (node.getType()) {
            case "ALL" -> node.getChildren().stream().allMatch(child -> evaluateNode(child, context));
            case "ANY" -> node.getChildren().stream().anyMatch(child -> evaluateNode(child, context));
            case "NOT" -> !evaluateNode(node.getChildren().get(0), context);
            case "CONDITION" -> evaluateCondition(node, context);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstType");
        };
    }

    @SuppressWarnings("unchecked")
    private boolean evaluateCondition(AstNode node, Map<String, Object> context) {
        ConditionOperator op = ConditionOperator.valueOf(node.getOperator());
        Object actualValue = resolveField(node.getField(), context);
        Object expectedValue = node.getValue();

        return switch (op) {
            case EQ -> actualValue != null && actualValue.equals(expectedValue);
            case NOT_EQ -> actualValue == null || !actualValue.equals(expectedValue);
            case IN -> {
                if (actualValue == null) yield false;
                if (expectedValue instanceof java.util.Collection<?> collection) {
                    yield collection.contains(actualValue);
                }
                yield actualValue.toString().contains(expectedValue.toString());
            }
            case NOT_IN -> {
                if (actualValue == null) yield true;
                if (expectedValue instanceof java.util.Collection<?> collection) {
                    yield !collection.contains(actualValue);
                }
                yield !actualValue.toString().contains(expectedValue.toString());
            }
            case CONTAINS -> {
                if (actualValue == null || expectedValue == null) yield false;
                yield actualValue.toString().contains(expectedValue.toString());
            }
            case EXISTS -> actualValue != null;
            case GT -> compareComparable(actualValue, expectedValue) > 0;
            case GTE -> compareComparable(actualValue, expectedValue) >= 0;
            case LT -> compareComparable(actualValue, expectedValue) < 0;
            case LTE -> compareComparable(actualValue, expectedValue) <= 0;
            case BETWEEN -> {
                if (expectedValue instanceof java.util.List<?> list && list.size() == 2) {
                    double val = ((Number) actualValue).doubleValue();
                    double low = ((Number) list.get(0)).doubleValue();
                    double high = ((Number) list.get(1)).doubleValue();
                    yield val >= low && val <= high;
                }
                yield false;
            }
            default -> true;
        };
    }

    private Object resolveField(String field, Map<String, Object> context) {
        String[] parts = field.split("\\.");
        Object current = context;
        for (String part : parts) {
            if (current instanceof Map<?, ?> map) {
                current = ((Map<String, Object>) map).get(part);
            } else {
                return null;
            }
        }
        return current;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private int compareComparable(Object a, Object b) {
        if (a instanceof Comparable ca && b instanceof Comparable cb) {
            return ca.compareTo(cb);
        }
        if (a instanceof Number na && b instanceof Number nb) {
            return Double.compare(na.doubleValue(), nb.doubleValue());
        }
        return String.valueOf(a).compareTo(String.valueOf(b));
    }
}
