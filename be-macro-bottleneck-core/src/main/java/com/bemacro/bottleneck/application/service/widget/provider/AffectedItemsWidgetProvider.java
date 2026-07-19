package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.input.BottleneckAffectedItemsProvider;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class AffectedItemsWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {

    private final StatisticsCalculator stats;
    private final List<BottleneckAffectedItemsProvider> providers;
    private final List<BottleneckWidgetDataPort> dataPorts;

    public AffectedItemsWidgetProvider(StatisticsCalculator stats,
                                       List<BottleneckAffectedItemsProvider> providers,
                                       List<BottleneckWidgetDataPort> dataPorts) {
        super(stats);
        this.stats = stats;
        this.providers = providers;
        this.dataPorts = dataPorts;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public TableWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        String ruleCode = getRequiredFilter(request, "ruleCode");

        Optional<BottleneckAffectedItemsProvider> specializedProvider = providers.stream()
                .filter(candidate -> candidate.getRuleCode().equals(ruleCode))
                .findFirst();

        if (specializedProvider.isPresent()) {
            BottleneckAffectedItemsProvider provider = specializedProvider.get();
            List<AffectedItemDto> affectedItems = provider.provide(
                    request,
                    toStartOfDayUtc(request.getDateRange().getStartDate()),
                    toEndOfDayUtc(request.getDateRange().getEndDate()));

            return TableWidgetData.builder()
                    .rows(affectedItems.stream().map(AffectedItemDto::getMetadata).toList())
                    .total(affectedItems.size())
                    .columns(provider.getColumns())
                    .build();
        }

        // Fallback to BottleneckWidgetDataPort
        BottleneckWidgetDataPort dataPort = resolveDataPort(request.getContextType());
        List<AffectedItemDto> affectedItems = dataPort.getAffectedItems(
                request.getAnalysisId(),
                ruleCode,
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        List<TableWidgetData.ColumnDef> columns = dataPort.getColumnsForAffectedItems(
                affectedItems.isEmpty() ? "UNKNOWN" : affectedItems.getFirst().getSubjectType(),
                ruleCode);

        return TableWidgetData.builder()
                .rows(affectedItems.stream().map(AffectedItemDto::getMetadata).toList())
                .total(affectedItems.size())
                .columns(columns)
                .build();
    }

    private BottleneckWidgetDataPort resolveDataPort(String contextType) {
        return dataPorts.stream()
                .filter(port -> port.getContextType().equals(contextType))
                .findFirst()
                .orElse(dataPorts.getFirst());
    }
}
