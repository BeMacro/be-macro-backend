package com.bemacro.bottleneck.infrastructure.config;

import com.bemacro.bottleneck.application.dto.widget.BottleneckDetailWidgetData;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BottleneckJacksonWidgetConfiguration {

    private final ObjectMapper objectMapper;

    public BottleneckJacksonWidgetConfiguration(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void registerWidgetDataSubtypes() {
        objectMapper.registerSubtypes(
                new NamedType(BottleneckDetailWidgetData.class, "BOTTLENECK_DETAIL"),
                new NamedType(SeveritySummaryWidgetData.class, "SEVERITY_SUMMARY")
        );
    }
}
