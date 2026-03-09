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
import java.util.Map;
@Service @RequiredArgsConstructor
public class AffectedItemsWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {
    private final List<BottleneckAffectedItemsProvider> providers;
    @Override public WidgetType getType() { return BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS; }
    @Override public Class<BottleneckWidgetRequest> getRequestClass() { return BottleneckWidgetRequest.class; }
    @Override public TableWidgetData getData(BottleneckWidgetRequest r) {
        validateRequest(r);
        String ruleCode = getRequiredFilter(r, "ruleCode");
        BottleneckAffectedItemsProvider p = providers.stream().filter(pr -> pr.getRuleCode().equals(ruleCode)).findFirst().orElseThrow();
        List<AffectedItemDto> items = p.provide(r, toStartOfDayUtc(r.getDateRange().getStartDate()), toEndOfDayUtc(r.getDateRange().getEndDate()));
        return TableWidgetData.builder().rows(items.stream().map(AffectedItemDto::getMetadata).toList()).total(items.size()).columns(List.of(buildColumnDef("displayName", "Name"))).build();
    }
}
