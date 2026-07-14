package com.bemacro.git.infrastructure.adapter.persistence.converter;

import com.bemacro.git.domain.entity.ExclusionConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import com.bemacro.git.domain.exception.GitException;

/**
 * JPA converter for ExclusionConfig JSONB storage.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Converter
public class ExclusionConfigJsonConverter implements AttributeConverter<ExclusionConfig, String> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(ExclusionConfig attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert ExclusionConfig to JSON", e);
            throw new GitException("Failed to convert ExclusionConfig to JSON", e);
        }
    }

    @Override
    public ExclusionConfig convertToEntityAttribute(String dbData) {
        if (StringUtils.isBlank(dbData)) {
            return null;
        }
        try {
            return objectMapper.readValue(dbData, ExclusionConfig.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse ExclusionConfig JSON", e);
            throw new GitException("Failed to parse ExclusionConfig JSON", e);
        }
    }
}