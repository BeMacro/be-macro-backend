package com.bemacro.git.infrastructure.adapter.persistence.converter;

import com.bemacro.git.domain.exception.GitException;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity.ChangedLineJson;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA converter for List of ChangedLine JSONB storage.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Converter
public class ChangedLineListJsonConverter implements AttributeConverter<List<ChangedLineJson>, String> {

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @Override
    public String convertToDatabaseColumn(List<ChangedLineJson> attribute) {
        if (CollectionUtils.isEmpty(attribute)) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert ChangedLine list to JSON", e);
            throw new GitException("Failed to convert ChangedLine list to JSON", e);
        }
    }

    @Override
    public List<ChangedLineJson> convertToEntityAttribute(String dbData) {
        if (StringUtils.isBlank(dbData) || "[]".equals(dbData)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(dbData, new TypeReference<List<ChangedLineJson>>() {});
        } catch (JsonProcessingException e) {
            log.error("Failed to parse ChangedLine list JSON", e);
            throw new GitException("Failed to parse ChangedLine list JSON", e);
        }
    }
}
