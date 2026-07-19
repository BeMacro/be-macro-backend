package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckDetailWidgetData;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.dto.widget.FormulaDisplayData;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class BottleneckDetailWidgetProvider extends BaseWidgetProvider<BottleneckDetailWidgetData, BottleneckWidgetRequest> {

    private final StatisticsCalculator stats;
    private final List<BottleneckWidgetDataPort> dataPorts;

    public BottleneckDetailWidgetProvider(StatisticsCalculator stats, List<BottleneckWidgetDataPort> dataPorts) {
        super(stats);
        this.stats = stats;
        this.dataPorts = dataPorts;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_DETAIL;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public BottleneckDetailWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        String ruleCode = getRequiredFilter(request, "ruleCode");
        BottleneckWidgetDataPort dataPort = resolveDataPort(request.getContextType());

        Map<String, BottleneckTypeDefinitionDto> defMap = dataPort.getTypeDefinitions().stream()
                .collect(Collectors.toMap(BottleneckTypeDefinitionDto::getTypeCode, Function.identity(), (a, b) -> a));

        BottleneckTypeDefinitionDto definition = defMap.get(ruleCode);

        List<BottleneckResultDto> results = dataPort.getResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        List<BottleneckResultDto> ruleResults = results.stream()
                .filter(r -> ruleCode.equals(r.getRuleCode()))
                .toList();

        String severity = ruleResults.isEmpty() ? "OK" : ruleResults.getFirst().getSeverity();
        int affectedCount = ruleResults.stream().mapToInt(BottleneckResultDto::getAffectedCount).sum();

        FormulaDisplayData formula = buildFormula(dataPort, ruleCode, ruleResults);

        return BottleneckDetailWidgetData.builder()
                .typeCode(ruleCode)
                .title(definition != null ? definition.getTitle() : ruleCode)
                .description(definition != null ? definition.getDescription() : null)
                .severity(severity)
                .formula(formula)
                .suggestedAction(definition != null ? definition.getSuggestedAction() : null)
                .category(definition != null ? definition.getCategory() : "OTHER")
                .affectedCount(affectedCount)
                .build();
    }

    private FormulaDisplayData buildFormula(BottleneckWidgetDataPort dataPort, String ruleCode,
                                            List<BottleneckResultDto> ruleResults) {
        Optional<AtomicRuleDefinition> ruleDef = dataPort.getRuleDefinition(ruleCode);
        if (ruleDef.isEmpty()) {
            return null;
        }

        AtomicRuleDefinition rule = ruleDef.get();
        double actualValue = ruleResults.stream()
                .flatMap(r -> {
                    if (r.getPayload() != null && r.getPayload().containsKey("actualValue")) {
                        Object val = r.getPayload().get("actualValue");
                        if (val instanceof Number number) {
                            return java.util.stream.Stream.of(number.doubleValue());
                        }
                    }
                    return java.util.stream.Stream.empty();
                })
                .findFirst()
                .orElse(0.0);

        return FormulaDisplayData.create(
                rule.getMetricType(),
                rule.getDefaultOperator().getSymbol(),
                rule.getDefaultValue(),
                actualValue);
    }

    private BottleneckWidgetDataPort resolveDataPort(String contextType) {
        return dataPorts.stream()
                .filter(port -> port.getContextType().equals(contextType))
                .findFirst()
                .orElse(dataPorts.getFirst());
    }
}
