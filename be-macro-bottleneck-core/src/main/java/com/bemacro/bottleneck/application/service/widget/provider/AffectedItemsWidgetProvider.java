package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.input.BottleneckAffectedItemsProvider;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AffectedItemsWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {

    private final List<BottleneckAffectedItemsProvider> providers;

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

        BottleneckAffectedItemsProvider provider = providers.stream()
                .filter(candidate -> candidate.getRuleCode().equals(ruleCode))
                .findFirst()
                .orElseThrow();

        List<AffectedItemDto> affectedItems = provider.provide(
                request,
                toStartOfDayUtc(request.getDateRange().getStartDate()),
                toEndOfDayUtc(request.getDateRange().getEndDate()));

        return TableWidgetData.builder()
                .rows(affectedItems.stream().map(AffectedItemDto::getMetadata).toList())
                .total(affectedItems.size())
                .columns(List.of(buildColumnDef("displayName", "Name")))
                .build();
    }
}
