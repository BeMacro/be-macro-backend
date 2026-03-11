package com.bemacro.git.infrastructure.config;

import com.bemacro.git.application.service.widget.dto.CodeVolumeWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GitJacksonWidgetConfiguration {

    private final ObjectMapper objectMapper;

    public GitJacksonWidgetConfiguration(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void registerWidgetDataSubtypes() {
        objectMapper.registerSubtypes(
                new NamedType(CodeVolumeWidgetData.class, "CODE_VOLUME")
        );
    }
}
