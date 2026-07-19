package com.bemacro.access.application.service;

import com.bemacro.access.domain.valueobject.AstNode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AstInterpreterTest {

    private AstInterpreter interpreter;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        interpreter = new AstInterpreter(objectMapper);
    }

    private Map<String, Object> context(Map<String, Object> subject, Map<String, Object> resource) {
        return Map.of(
            "subject", subject != null ? subject : Map.of(),
            "resource", resource != null ? resource : Map.of(),
            "environment", Map.of("currentTime", System.currentTimeMillis())
        );
    }

    @Nested
    @DisplayName("EQ operator")
    class EqOperator {

        @Test
        @DisplayName("EQ should match equal values")
        void eq_match() {
            AstNode node = AstNode.builder()
                    .type("CONDITION").operator("EQ")
                    .field("subject.workforceType").value("OUTSOURCED")
                    .build();
            String json = toJson(node);
            var ctx = context(Map.of("workforceType", "OUTSOURCED"), null);

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }

        @Test
        @DisplayName("EQ should reject different values")
        void eq_noMatch() {
            AstNode node = AstNode.builder()
                    .type("CONDITION").operator("EQ")
                    .field("subject.workforceType").value("OUTSOURCED")
                    .build();
            String json = toJson(node);
            var ctx = context(Map.of("workforceType", "EMPLOYEE"), null);

            assertThat(interpreter.evaluate(json, ctx)).isFalse();
        }
    }

    @Nested
    @DisplayName("ALL / ANY / NOT operators")
    class LogicalOperators {

        @Test
        @DisplayName("ALL should require all conditions true")
        void all_requiresAll() {
            AstNode node = AstNode.builder().type("ALL").children(List.of(
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.x").value("a").build(),
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.y").value("b").build()
            )).build();
            String json = toJson(node);
            var ctx = context(Map.of("x", "a", "y", "b"), null);

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }

        @Test
        @DisplayName("ALL should fail if one condition is false")
        void all_failsOnFalse() {
            AstNode node = AstNode.builder().type("ALL").children(List.of(
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.x").value("a").build(),
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.y").value("WRONG").build()
            )).build();
            String json = toJson(node);
            var ctx = context(Map.of("x", "a", "y", "b"), null);

            assertThat(interpreter.evaluate(json, ctx)).isFalse();
        }

        @Test
        @DisplayName("ANY should succeed if at least one condition is true")
        void any_succeedsOnOneTrue() {
            AstNode node = AstNode.builder().type("ANY").children(List.of(
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.x").value("a").build(),
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.y").value("WRONG").build()
            )).build();
            String json = toJson(node);
            var ctx = context(Map.of("x", "a", "y", "b"), null);

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }

        @Test
        @DisplayName("NOT should invert the result")
        void not_inverts() {
            AstNode node = AstNode.builder().type("NOT").children(List.of(
                AstNode.builder().type("CONDITION").operator("EQ").field("subject.x").value("a").build()
            )).build();
            String json = toJson(node);
            var ctx = context(Map.of("x", "b"), null);

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }
    }

    @Nested
    @DisplayName("IN / GT / BETWEEN operators")
    class OtherOperators {

        @Test
        @DisplayName("IN should match value in list")
        void in_matchesList() {
            AstNode node = AstNode.builder()
                    .type("CONDITION").operator("IN")
                    .field("subject.workforceType")
                    .value(List.of("OUTSOURCED", "CONTRACTOR"))
                    .build();
            String json = toJson(node);
            var ctx = context(Map.of("workforceType", "OUTSOURCED"), null);

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }

        @Test
        @DisplayName("GT should compare numbers correctly")
        void gt_comparesNumbers() {
            AstNode node = AstNode.builder()
                    .type("CONDITION").operator("GT")
                    .field("relationship.depth").value(2)
                    .build();
            String json = toJson(node);
            var ctx = context(null, null);
            ctx = Map.of("relationship", Map.of("depth", 3), "environment", Map.of("currentTime", 0L));

            assertThat(interpreter.evaluate(json, ctx)).isTrue();
        }
    }

        private String toJson(AstNode node) {
            try {
                return objectMapper.writeValueAsString(node);
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialize AST node to JSON", e);
            }
        }
    }
