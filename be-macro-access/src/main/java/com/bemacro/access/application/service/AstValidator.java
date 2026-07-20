package com.bemacro.access.application.service;

import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.access.domain.valueobject.AstNode;
import com.bemacro.access.domain.valueobject.ConditionOperator;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class AstValidator {

    private static final Set<String> ALLOWED_TYPES = Set.of("ALL", "ANY", "NOT", "CONDITION");
    private static final int MAX_DEPTH = 10;
    private static final int MAX_NODES = 100;

    private static final Set<String> ALLOWED_SUBJECT_FIELDS = Set.of(
        "subject.id", "subject.organizationIds", "subject.teamIds",
        "subject.roles", "subject.workforceType"
    );
    private static final Set<String> ALLOWED_RESOURCE_FIELDS = Set.of(
        "resource.type", "resource.organizationId", "resource.teamId", "resource.classification"
    );
    private static final Set<String> ALLOWED_RELATIONSHIP_FIELDS = Set.of(
        "relationship.depth", "relationship.path"
    );
    private static final Set<String> ALLOWED_ENVIRONMENT_FIELDS = Set.of(
        "environment.currentTime"
    );

    // Operators AstInterpreter actually evaluates. IS_MEMBER_OF/HAS_ROLE/IN_SUBTREE_OF/
    // RELATION_DEPTH_LTE/IN_TEAM_GROUP exist on ConditionOperator but have no evaluation
    // logic — rejecting them here (rather than only failing later at evaluation time)
    // stops a rule that can never be evaluated from being saved in the first place.
    private static final Set<ConditionOperator> EVALUABLE_OPERATORS = Set.of(
        ConditionOperator.EQ, ConditionOperator.NOT_EQ, ConditionOperator.IN, ConditionOperator.NOT_IN,
        ConditionOperator.CONTAINS, ConditionOperator.EXISTS, ConditionOperator.GT, ConditionOperator.GTE,
        ConditionOperator.LT, ConditionOperator.LTE, ConditionOperator.BETWEEN
    );

    private final ObjectMapper objectMapper;

    public void validate(String conditionTreeJson) {
        if (StringUtils.isBlank(conditionTreeJson)) return;

        AstNode root;
        try {
            root = objectMapper.readValue(conditionTreeJson, AstNode.class);
        } catch (JacksonException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstJson");
        }

        int[] nodeCount = {0};
        validateNode(root, 0, nodeCount);
    }

    private void validateNode(AstNode node, int depth, int[] nodeCount) {
        if (depth > MAX_DEPTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astMaxDepthExceeded");
        }
        nodeCount[0]++;
        if (nodeCount[0] > MAX_NODES) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astMaxNodesExceeded");
        }

        if (!ALLOWED_TYPES.contains(node.getType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstType");
        }

        switch (node.getType()) {
            case "ALL", "ANY" -> {
                if (CollectionUtils.isEmpty(node.getChildren())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astAllAnyRequiresChildren");
                }
                for (AstNode child : node.getChildren()) {
                    validateNode(child, depth + 1, nodeCount);
                }
            }
            case "NOT" -> {
                if (Objects.isNull(node.getChildren()) || node.getChildren().size() != 1) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astNotRequiresSingleChild");
                }
                validateNode(node.getChildren().get(0), depth + 1, nodeCount);
            }
            case "CONDITION" -> validateCondition(node);
        }
    }

    private void validateCondition(AstNode node) {
        String operator = node.getOperator();
        String field = node.getField();

        if (Objects.isNull(operator) || Objects.isNull(field)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astConditionRequiresOperatorAndField");
        }

        ConditionOperator conditionOperator;
        try {
            conditionOperator = ConditionOperator.valueOf(operator);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.invalidAstOperator");
        }
        if (!EVALUABLE_OPERATORS.contains(conditionOperator)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.unsupportedOperator");
        }

        boolean fieldValid = ALLOWED_SUBJECT_FIELDS.contains(field)
            || ALLOWED_RESOURCE_FIELDS.contains(field)
            || ALLOWED_RELATIONSHIP_FIELDS.contains(field)
            || ALLOWED_ENVIRONMENT_FIELDS.contains(field);

        if (!fieldValid) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.astFieldNotAllowed");
        }
    }
}
