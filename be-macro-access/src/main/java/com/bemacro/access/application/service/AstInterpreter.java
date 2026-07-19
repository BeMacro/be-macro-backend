package com.bemacro.access.application.service;

import com.bemacro.access.domain.valueobject.AstNode;
import com.bemacro.access.domain.valueobject.ConditionOperator;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import org.apache.commons.lang3.StringUtils;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
public class AstInterpreter {

    private static final long TIMEOUT_MS = 1000;
    private static final int POOL_SIZE = Math.max(2, Runtime.getRuntime().availableProcessors());

    private final ObjectMapper objectMapper;

    // A single shared, bounded pool reused across evaluate() calls. Creating and tearing down an
    // executor on every call was wasteful under the per-request authorization load. Daemon threads
    // ensure the pool never blocks JVM shutdown; @PreDestroy handles orderly cleanup.
    private final ExecutorService executor = Executors.newFixedThreadPool(POOL_SIZE, new ThreadFactory() {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "ast-interpreter-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    });

    public boolean evaluate(String conditionTreeJson, Map<String, Object> context) {
        if (StringUtils.isBlank(conditionTreeJson)) return true;

        AstNode root;
        try {
            root = objectMapper.readValue(conditionTreeJson, AstNode.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstJson");
        }

        Future<Boolean> future = executor.submit(() -> evaluateNode(root, context));
        try {
            return future.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astTimeout");
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astEvaluationFailed");
        } catch (ExecutionException e) {
            future.cancel(true);
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astEvaluationFailed");
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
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
            case EQ -> Objects.nonNull(actualValue) && actualValue.equals(expectedValue);
            case NOT_EQ -> Objects.isNull(actualValue) || !actualValue.equals(expectedValue);
            case IN -> {
                if (Objects.isNull(actualValue)) yield false;
                if (expectedValue instanceof java.util.Collection<?> collection) {
                    yield collection.contains(actualValue);
                }
                yield actualValue.toString().contains(expectedValue.toString());
            }
            case NOT_IN -> {
                if (Objects.isNull(actualValue)) yield true;
                if (expectedValue instanceof java.util.Collection<?> collection) {
                    yield !collection.contains(actualValue);
                }
                yield !actualValue.toString().contains(expectedValue.toString());
            }
            case CONTAINS -> {
                if (Objects.isNull(actualValue) || Objects.isNull(expectedValue)) yield false;
                yield actualValue.toString().contains(expectedValue.toString());
            }
            case EXISTS -> Objects.nonNull(actualValue);
            case GT -> compareComparable(actualValue, expectedValue) > 0;
            case GTE -> compareComparable(actualValue, expectedValue) >= 0;
            case LT -> compareComparable(actualValue, expectedValue) < 0;
            case LTE -> compareComparable(actualValue, expectedValue) <= 0;
            case BETWEEN -> {
                if (expectedValue instanceof java.util.List<?> list && list.size() == 2) {
                    double actualNumericValue = ((Number) actualValue).doubleValue();
                    double low = ((Number) list.get(0)).doubleValue();
                    double high = ((Number) list.get(1)).doubleValue();
                    yield actualNumericValue >= low && actualNumericValue <= high;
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
