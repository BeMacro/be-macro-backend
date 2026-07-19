package com.bemacro.git.infrastructure.adapter.persistence.converter;

import com.bemacro.git.domain.exception.GitException;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * JPA converter for Contributor JSONB storage.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Converter
public class ContributorJsonConverter implements AttributeConverter<ContributorJson, String> {

    private static final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(ContributorJson attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attribute);
        } catch (JacksonException e) {
            log.error("Failed to convert Contributor to JSON", e);
            throw new GitException("Failed to convert Contributor to JSON", e);
        }
    }

    @Override
    public ContributorJson convertToEntityAttribute(String dbData) {
        if (StringUtils.isBlank(dbData)) {
            return null;
        }
        try {
            return objectMapper.readValue(dbData, ContributorJson.class);
        } catch (JacksonException e) {
            log.error("Failed to parse Contributor JSON", e);
            throw new GitException("Failed to parse Contributor JSON", e);
        }
    }
}
