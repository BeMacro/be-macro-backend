package com.bemacro.bottleneck.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.widget.math.BottleneckMathCalculator;
import com.bemacro.bottleneck.widget.model.request.BottleneckWidgetRequest;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.widget.model.request.DateRange;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.BaseWidgetProvider;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Abstract base class for all bottleneck widget providers.
 * Handles port selection based on context type and provides common utilities.
 */
public abstract class AbstractBottleneckWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, BottleneckWidgetRequest> {

    @Autowired
    protected BottleneckMathCalculator bottleneckCalculator;

    @Autowired
    protected List<BottleneckWidgetDataPort> dataPorts;

    private Map<String, BottleneckWidgetDataPort> dataPortMap;

    /**
     * Get the data port for the specified context type.
     *
     * @param contextType "DEVELOPMENT" or "SPECIFICATION"
     * @return The appropriate data port
     */
    protected BottleneckWidgetDataPort getDataPort(String contextType) {
        if (dataPortMap == null) {
            dataPortMap = dataPorts.stream()
                .collect(Collectors.toMap(
                    BottleneckWidgetDataPort::getContextType,
                    Function.identity()
                ));
        }

        BottleneckWidgetDataPort port = dataPortMap.get(contextType);
        Assert.validateNotNull(port, "error.unknownContextType", contextType);
        return port;
    }

    /**
     * Fetch bottleneck results for the current period.
     */
    protected List<BottleneckResultDto> fetchResults(BottleneckWidgetRequest request) {
        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        DateRange range = getDateRange(request);

        return port.getResults(
            request.getAnalysisId(),
            range.getStartDate(),
            range.getEndDate()
        );
    }

    /**
     * Fetch bottleneck results for the previous period (for comparison).
     */
    protected List<BottleneckResultDto> fetchPreviousResults(BottleneckWidgetRequest request) {
        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        DateRange range = getDateRange(request);

        return port.getPreviousPeriodResults(
            request.getAnalysisId(),
            range.getStartDate(),
            range.getEndDate()
        );
    }

    /**
     * Get the date range from request, with defaults.
     */
    protected DateRange getDateRange(BottleneckWidgetRequest request) {
        DateRange range = request.getDateRange();
        if (range == null) {
            // Default to last 30 days
            LocalDate endDate = LocalDate.now();
            LocalDate startDate = endDate.minusDays(30);
            return DateRange.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build();
        }
        return range;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    protected void validateRequest(BottleneckWidgetRequest request) {
        super.validateRequest(request);
        Assert.requireState(
            request.getContextType() != null && !request.getContextType().isBlank(),
            ErrorCode.BAD_REQUEST,
            "error.contextTypeRequired"
        );
    }
}
