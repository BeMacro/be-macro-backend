package com.bemacro.bottleneck.infrastructure.config;

import com.bemacro.bottleneck.application.dto.widget.BottleneckDetailWidgetData;
import com.bemacro.bottleneck.application.dto.widget.SeveritySummaryWidgetData;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.jsontype.NamedType;

@Configuration
public class BottleneckJacksonWidgetConfiguration {

    @Bean
    public JsonMapperBuilderCustomizer bottleneckWidgetDataSubtypesCustomizer() {
        return builder -> builder.registerSubtypes(
                new NamedType(BottleneckDetailWidgetData.class, "BOTTLENECK_DETAIL"),
                new NamedType(SeveritySummaryWidgetData.class, "SEVERITY_SUMMARY")
        );
    }
}
