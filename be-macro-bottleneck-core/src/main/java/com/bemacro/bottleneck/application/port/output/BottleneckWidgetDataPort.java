package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.widget.application.dto.response.TableWidgetData;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for providing data to bottleneck widgets.
 * Modules implement this interface to supply their specific bottleneck data
 * to the reusable widget providers.
 *
 * This port enables the widget system to work across all modules
 * (Development, Specification, etc.) with module-specific data.
 */
public interface BottleneckWidgetDataPort {

    /**
     * Get the context type this adapter handles.
     *
     * @return "DEVELOPMENT" for git module, "SPECIFICATION" for specification module
     */
    String getContextType();

    /**
     * Get bottleneck results for a context within a date range.
     *
     * @param contextId Analysis ID (development analysis or specification analysis)
     * @param startDate Start of the date range (inclusive)
     * @param endDate End of the date range (inclusive)
     * @return List of bottleneck results for the period
     */
    List<BottleneckResultDto> getResults(UUID contextId, LocalDate startDate, LocalDate endDate);

    /**
     * Get bottleneck results for the previous period (for comparison).
     * The previous period is calculated as the same duration before startDate.
     *
     * @param contextId Analysis ID
     * @param startDate Start of the current date range
     * @param endDate End of the current date range
     * @return List of bottleneck results for the previous period
     */
    List<BottleneckResultDto> getPreviousPeriodResults(UUID contextId, LocalDate startDate, LocalDate endDate);

    /**
     * Get the total number of possible bottleneck types in this module.
     * Used for health score calculation: OK types = total - triggered.
     *
     * @return Total number of bottleneck types
     */
    int getTotalBottleneckTypes();

    /**
     * Get all bottleneck type definitions for this module.
     *
     * @return List of bottleneck type definitions
     */
    List<BottleneckTypeDefinitionDto> getTypeDefinitions();

    /**
     * Get the atomic rule definition for a specific rule code.
     * Used for displaying the formula (metricType, operator, threshold).
     *
     * @param ruleCode The rule code (e.g., "SLOW_PICKUP")
     * @return Optional rule definition, empty if not found
     */
    Optional<AtomicRuleDefinition> getRuleDefinition(String ruleCode);

    /**
     * Get items affected by a specific bottleneck type.
     *
     * @param contextId Analysis ID
     * @param typeCode Bottleneck type code
     * @param startDate Start of the date range
     * @param endDate End of the date range
     * @return List of affected items (PRs, Commits, or Spec Items)
     */
    List<AffectedItemDto> getAffectedItems(UUID contextId, String typeCode, LocalDate startDate, LocalDate endDate);

    /**
     * Get column definitions for affected items table.
     * Each module defines its own columns based on subject type and bottleneck type.
     *
     * @param subjectType The type of subject (PR, COMMIT, FILE, SPEC_ITEM)
     * @param ruleCode The bottleneck rule code (for bottleneck-specific columns)
     * @return List of column definitions for the affected items table
     */
    default List<TableWidgetData.ColumnDef> getColumnsForAffectedItems(String subjectType, String ruleCode) {
        // Default implementation - modules should override for custom columns
        return List.of(
            TableWidgetData.ColumnDef.builder()
                .title("Name")
                .dataIndex("name")
                .key("name")
                .sorter(true)
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Type")
                .dataIndex("type")
                .key("type")
                .sorter(true)
                .build()
        );
    }
}
