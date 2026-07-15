package com.bemacro.access.domain.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AstNode {

    private String type;

    private String operator;

    private String field;

    private Object value;

    private List<AstNode> children;

    private Map<String, Object> metadata;
}
