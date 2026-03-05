package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckDetailWidgetData;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.dto.widget.FormulaDisplayData;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Widget provider for single bottleneck detail.
 * Shows formula, description, and suggested action.
 * Affected items are fetched via separate AFFECTED_ITEMS widget for lazy loading.
 */
@Component
public class BottleneckDetailWidgetProvider extends AbstractBottleneckWidgetProvider<BottleneckDetailWidgetData> {

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_DETAIL;
    }

    @Override
    public BottleneckDetailWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        // Get type code from filters
        String typeCode = getRequiredFilter(request, "typeCode");

        BottleneckWidgetDataPort port = getDataPort(request.getContextType());

        // Get type definition
        BottleneckTypeDefinitionDto definition = port.getTypeDefinitions().stream()
            .filter(d -> d.getTypeCode().equals(typeCode))
            .findFirst()
            .orElse(null);

        // Get results for this type
        List<BottleneckResultDto> allResults = fetchResults(request);
        Optional<BottleneckResultDto> result = allResults.stream()
            .filter(r -> r.getRuleCode().equals(typeCode))
            .findFirst();

        // Get rule definition for formula display
        Optional<AtomicRuleDefinition> ruleDefinition = port.getRuleDefinition(typeCode);

        // Build formula display
        FormulaDisplayData formula = null;
        if (ruleDefinition.isPresent() && result.isPresent()) {
            AtomicRuleDefinition rule = ruleDefinition.get();
            Map<String, Object> payload = result.get().getPayload();
            double actualValue = payload != null && payload.get("actualValue") != null
                ? ((Number) payload.get("actualValue")).doubleValue()
                : 0.0;

            formula = FormulaDisplayData.create(
                rule.getMetricType(),
                rule.getDefaultOperator().getSymbol(),
                rule.getDefaultValue(),
                actualValue
            );
            formula.setMetricDisplayName(rule.getName());
        }

        // Get affected count only (details fetched via AFFECTED_ITEMS widget)
        int affectedCount = result.map(BottleneckResultDto::getAffectedCount).orElse(0);

        return BottleneckDetailWidgetData.builder()
            .typeCode(typeCode)
            .title(definition != null ? definition.getTitle() : typeCode)
            .description(definition != null ? definition.getDescription() : null)
            .severity(result.map(BottleneckResultDto::getSeverity).orElse("OK"))
            .formula(formula)
            .suggestedAction(definition != null ? definition.getSuggestedAction() : null)
            .category(definition != null ? definition.getCategory() : null)
            .affectedCount(affectedCount)
            .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_DETAIL.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_DETAIL.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_DETAIL.getDescription())
            .visualizationType(VisualizationType.CARD_LIST.getCode())
            .supportedFilters(List.of("typeCode"))
            .build();
    }
}
