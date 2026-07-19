package com.bemacro.access.application.service;

import com.bemacro.access.domain.valueobject.AstNode;
import com.bemacro.exception.BusinessException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

class AstValidatorTest {

    private AstValidator validator;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        validator = new AstValidator(objectMapper);
    }

    @Nested
    @DisplayName("Type validation")
    class TypeValidation {

        @Test
        @DisplayName("Invalid AST type should be rejected")
        void invalidType_shouldReject() {
            AstNode node = AstNode.builder().type("INVALID").build();
            String json = toJson(node);

            assertThatThrownBy(() -> validator.validate(json))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("invalidAstType");
        }

        @Test
        @DisplayName("ALL with no children should be rejected")
        void allWithoutChildren_shouldReject() {
            AstNode node = AstNode.builder().type("ALL").build();
            String json = toJson(node);

            assertThatThrownBy(() -> validator.validate(json))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("RequiresChildren");
        }
    }

    @Nested
    @DisplayName("Depth limit")
    class DepthLimit {

        @Test
        @DisplayName("Nested AST beyond max depth should be rejected")
        void deepNesting_shouldReject() {
            AstNode deep = buildDeepNode(15);
            String json = toJson(deep);

            assertThatThrownBy(() -> validator.validate(json))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("MaxDepth");
        }

        @Test
        @DisplayName("Valid depth should pass")
        void validDepth_shouldPass() {
            AstNode valid = buildDeepNode(5);
            String json = toJson(valid);

            assertThatCode(() -> validator.validate(json))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("Field allowlist")
    class FieldAllowlist {

        @Test
        @DisplayName("Field not in allowlist should be rejected")
        void invalidField_shouldReject() {
            AstNode node = AstNode.builder()
                    .type("CONDITION")
                    .operator("EQ")
                    .field("subject.password")
                    .value("secret")
                    .build();
            String json = toJson(node);

            assertThatThrownBy(() -> validator.validate(json))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("FieldNotAllowed");
        }

        @Test
        @DisplayName("Allowed subject field should pass")
        void allowedSubjectField_shouldPass() {
            AstNode node = AstNode.builder()
                    .type("CONDITION")
                    .operator("EQ")
                    .field("subject.workforceType")
                    .value("OUTSOURCED")
                    .build();
            String json = toJson(node);

            assertThatCode(() -> validator.validate(json))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("Operator validation")
    class OperatorValidation {

        @Test
        @DisplayName("Invalid operator should be rejected")
        void invalidOperator_shouldReject() {
            AstNode node = AstNode.builder()
                    .type("CONDITION")
                    .operator("INVALID_OP")
                    .field("subject.id")
                    .value("x")
                    .build();
            String json = toJson(node);

            assertThatThrownBy(() -> validator.validate(json))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("invalidAstOperator");
        }
    }

    private AstNode buildDeepNode(int depth) {
        if (depth <= 0) {
            return AstNode.builder()
                    .type("CONDITION")
                    .operator("EQ")
                    .field("subject.id")
                    .value("test")
                    .build();
        }
        return AstNode.builder()
                .type("ALL")
                .children(List.of(buildDeepNode(depth - 1)))
                .build();
    }

    private String toJson(AstNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize AST node to JSON", e);
        }
    }
}
