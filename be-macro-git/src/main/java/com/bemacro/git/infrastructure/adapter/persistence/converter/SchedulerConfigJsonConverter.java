package com.bemacro.git.infrastructure.adapter.persistence.converter;

import com.bemacro.git.domain.entity.SchedulerConfig;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import com.bemacro.git.domain.exception.GitException;

/**
 * JPA converter for SchedulerConfig JSONB storage.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Converter
public class SchedulerConfigJsonConverter implements AttributeConverter<SchedulerConfig, String> {

    private static final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(SchedulerConfig attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JacksonException e) {
            log.error("Failed to convert SchedulerConfig to JSON", e);
            throw new GitException("Failed to convert SchedulerConfig to JSON", e);
        }
    }

    @Override
    public SchedulerConfig convertToEntityAttribute(String dbData) {
        if (StringUtils.isBlank(dbData)) {
            return null;
        }
        try {
            return objectMapper.readValue(dbData, SchedulerConfig.class);
        } catch (JacksonException e) {
            log.error("Failed to parse SchedulerConfig JSON", e);
            throw new GitException("Failed to parse SchedulerConfig JSON", e);
        }
    }
}