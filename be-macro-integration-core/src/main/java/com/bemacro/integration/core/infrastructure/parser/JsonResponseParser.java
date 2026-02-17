package com.bemacro.integration.core.infrastructure.parser;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Common JSON response parser for all integrations.
 */
@Slf4j
@Component
public class JsonResponseParser {

    private final ObjectMapper objectMapper;

    public JsonResponseParser() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Parse JSON string to JsonNode.
     */
    public JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON response", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse response: " + e.getMessage());
        }
    }

    /**
     * Parse JSON string to specific type.
     */
    public <T> T parse(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON response to {}", type.getSimpleName(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse response: " + e.getMessage());
        }
    }

    /**
     * Get string value from JSON path.
     */
    public String getString(JsonNode node, String fieldName) {
        return node.path(fieldName).asText();
    }

    /**
     * Get string value from JSON path with default.
     */
    public String getString(JsonNode node, String fieldName, String defaultValue) {
        JsonNode fieldNode = node.path(fieldName);
        return fieldNode.isMissingNode() || fieldNode.isNull() ? defaultValue : fieldNode.asText();
    }

    /**
     * Get int value from JSON path.
     */
    public int getInt(JsonNode node, String fieldName) {
        return node.path(fieldName).asInt();
    }

    /**
     * Get int value from JSON path with default.
     */
    public int getInt(JsonNode node, String fieldName, int defaultValue) {
        JsonNode fieldNode = node.path(fieldName);
        return fieldNode.isMissingNode() || fieldNode.isNull() ? defaultValue : fieldNode.asInt();
    }

    /**
     * Get boolean value from JSON path.
     */
    public boolean getBoolean(JsonNode node, String fieldName) {
        return node.path(fieldName).asBoolean();
    }
}
