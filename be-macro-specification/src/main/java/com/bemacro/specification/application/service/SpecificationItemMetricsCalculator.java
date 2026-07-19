package com.bemacro.specification.application.service;

import com.bemacro.specification.domain.entity.DefectConfig;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Calculates flow metrics for specification items based on state history.
 * Computes cycle time, lead time, time in phases, reaction time, sub-phase
 * timing, and regression count.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationItemMetricsCalculator {

    /**
     * Calculates metrics for a work item based on its state transition history.
     *
     * @param stateHistory list of state transitions (ordered by time ascending)
     * @param analysis     the specification analysis configuration
     * @param itemType     the work item type (for defect detection)
     * @param createdAt    when the item was created
     * @param resolvedAt   when the item was resolved (null if not resolved)
     * @return calculated metrics
     */
    public SpecificationItemMetrics calculate(
            List<StateTransition> stateHistory,
            SpecificationAnalysis analysis,
            String itemType,
            Instant createdAt,
            Instant resolvedAt) {

        if (CollectionUtils.isEmpty(stateHistory)) {
            log.debug("No state history available; returning empty metrics");
            return SpecificationItemMetrics.builder()
                    .cycleTimeDays(null)
                    .leadTimeDays(null)
                    .timeInBacklogDays(null)
                    .timeInProgressDays(null)
                    .firstInProgressAt(null)
                    .regressionCount(0)
                    .isDefect(isDefect(itemType, analysis.getDefectConfig()))
                    .reactionTimeDays(null)
                    .subPhaseTimes(Map.of())
                    .build();
        }

        Instant firstInProgressAt = null;
        Instant lastDoneAt = null;
        double timeInBacklogDays = 0.0;
        double timeInProgressDays = 0.0;
        int regressionCount = 0;
        String previousPhase = null;
        Map<String, Double> subPhaseTimes = new LinkedHashMap<>();

        for (int i = 0; i < stateHistory.size(); i++) {
            StateTransition transition = stateHistory.get(i);
            String currentPhase = mapToPhase(transition.toState(), analysis);
            Instant transitionTime = transition.timestamp();
            Instant nextTransitionTime = (i + 1 < stateHistory.size())
                    ? stateHistory.get(i + 1).timestamp()
                    : (resolvedAt != null ? resolvedAt : Instant.now());

            // Track first IN_PROGRESS timestamp
            if ("IN_PROGRESS".equals(currentPhase) && firstInProgressAt == null) {
                firstInProgressAt = transitionTime;
            }

            // Track last DONE timestamp
            if ("DONE".equals(currentPhase)) {
                lastDoneAt = transitionTime;
            }

            // Calculate time spent in phase
            double daysInPhase = calculateDaysBetween(transitionTime, nextTransitionTime);
            if ("BACKLOG".equals(currentPhase)) {
                timeInBacklogDays += daysInPhase;
            } else if ("IN_PROGRESS".equals(currentPhase)) {
                timeInProgressDays += daysInPhase;

                // Track sub-phase timing using PhaseConfig name
                String subPhaseName = findSubPhaseName(transition.toState(), analysis);
                if (Objects.nonNull(subPhaseName)) {
                    subPhaseTimes.merge(subPhaseName, daysInPhase, Double::sum);
                }
            }

            // Detect regressions (moving backwards in the workflow)
            if (previousPhase != null && isRegression(previousPhase, currentPhase)) {
                regressionCount++;
                log.debug("Regression detected: {} -> {}", previousPhase, currentPhase);
            }

            previousPhase = currentPhase;
        }

        // Calculate cycle time (first IN_PROGRESS to DONE)
        Double cycleTimeDays = null;
        if (Objects.nonNull(firstInProgressAt) && Objects.nonNull(lastDoneAt)) {
            cycleTimeDays = calculateDaysBetween(firstInProgressAt, lastDoneAt);
        }

        // Calculate lead time (creation to DONE)
        Double leadTimeDays = null;
        if (Objects.nonNull(createdAt) && Objects.nonNull(lastDoneAt)) {
            leadTimeDays = calculateDaysBetween(createdAt, lastDoneAt);
        }

        // Calculate reaction time (creation to first IN_PROGRESS)
        Double reactionTimeDays = null;
        if (Objects.nonNull(createdAt) && Objects.nonNull(firstInProgressAt)) {
            reactionTimeDays = calculateDaysBetween(createdAt, firstInProgressAt);
        }

        return SpecificationItemMetrics.builder()
                .cycleTimeDays(cycleTimeDays)
                .leadTimeDays(leadTimeDays)
                .timeInBacklogDays(timeInBacklogDays > 0 ? timeInBacklogDays : null)
                .timeInProgressDays(timeInProgressDays > 0 ? timeInProgressDays : null)
                .firstInProgressAt(firstInProgressAt)
                .regressionCount(regressionCount)
                .isDefect(isDefect(itemType, analysis.getDefectConfig()))
                .reactionTimeDays(reactionTimeDays)
                .subPhaseTimes(subPhaseTimes)
                .build();
    }

    /**
     * Finds the sub-phase (PhaseConfig) name for a given state within IN_PROGRESS
     * phases.
     */
    private String findSubPhaseName(String state, SpecificationAnalysis analysis) {
        if (Objects.isNull(state))
            return null;
        for (PhaseConfig phase : analysis.getInProgressPhases()) {
            if (containsIgnoreCase(phase.getActiveStatuses(), state) ||
                    containsIgnoreCase(phase.getWaitStatuses(), state)) {
                return phase.getName();
            }
        }
        return "In Progress"; // fallback
    }

    /**
     * Maps a raw state to a normalized phase (BACKLOG, IN_PROGRESS, DONE).
     */
    private String mapToPhase(String state, SpecificationAnalysis analysis) {
        if (Objects.isNull(state))
            return "UNKNOWN";

        if (containsIgnoreCase(analysis.getDoneStatuses(), state)) {
            return "DONE";
        }

        if (isInPhases(analysis.getInProgressPhases(), state)) {
            return "IN_PROGRESS";
        }

        if (isInPhases(analysis.getBacklogPhases(), state)) {
            return "BACKLOG";
        }

        if (isInPhases(analysis.getTodoPhases(), state)) {
            return "TODO";
        }

        return "UNKNOWN";
    }

    private boolean containsIgnoreCase(List<String> list, String value) {
        if (Objects.isNull(list) || Objects.isNull(value))
            return false;
        return list.stream().anyMatch(s -> s.equalsIgnoreCase(value));
    }

    private boolean isInPhases(List<PhaseConfig> phases, String state) {
        if (Objects.isNull(phases))
            return false;
        return phases.stream().anyMatch(phase -> containsIgnoreCase(phase.getActiveStatuses(), state) ||
                containsIgnoreCase(phase.getWaitStatuses(), state));
    }

    private static final Map<String, Integer> PHASE_ORDER = Map.of(
            "BACKLOG", 0, "TODO", 1, "IN_PROGRESS", 2, "DONE", 3
    );

    /**
     * Detects if a transition is a regression (moving backwards).
     * DONE -> IN_PROGRESS or IN_PROGRESS -> BACKLOG is a regression.
     */
    private boolean isRegression(String fromPhase, String toPhase) {
        int fromOrd = PHASE_ORDER.getOrDefault(fromPhase, -1);
        int toOrd = PHASE_ORDER.getOrDefault(toPhase, -1);
        return fromOrd > toOrd && toOrd >= 0;
    }

    /**
     * Determines if an item type is a defect based on configuration.
     */
    private boolean isDefect(String itemType, DefectConfig defectConfig) {
        if (Objects.isNull(itemType) || Objects.isNull(defectConfig))
            return false;
        List<String> bugTypes = defectConfig.getBugTypes();
        return Objects.nonNull(bugTypes) && bugTypes.stream()
                .anyMatch(bugType -> bugType.equalsIgnoreCase(itemType));
    }

    private double calculateDaysBetween(Instant from, Instant to) {
        if (Objects.isNull(from) || Objects.isNull(to))
            return 0.0;
        long hours = Duration.between(from, to).toHours();
        return hours / 24.0;
    }

    /**
     * Represents a state transition in work item history.
     */
    public record StateTransition(
            Instant timestamp,
            String fromState,
            String toState) {
    }

    /**
     * Calculated metrics for a specification item.
     */
    @Builder
    public record SpecificationItemMetrics(
            Double cycleTimeDays,
            Double leadTimeDays,
            Double timeInBacklogDays,
            Double timeInProgressDays,
            Instant firstInProgressAt,
            int regressionCount,
            boolean isDefect,
            Double reactionTimeDays,
            Map<String, Double> subPhaseTimes) {
        /**
         * Returns true if the item has excessive regressions (ping-pong).
         */
        public boolean isPingPong(int threshold) {
            return regressionCount >= threshold;
        }

        /**
         * Returns true if cycle time exceeds threshold.
         */
        public boolean hasLongCycleTime(double thresholdDays) {
            return cycleTimeDays != null && cycleTimeDays > thresholdDays;
        }
    }
}
