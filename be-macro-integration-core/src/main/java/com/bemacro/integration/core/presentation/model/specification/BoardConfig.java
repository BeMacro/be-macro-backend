package com.bemacro.integration.core.presentation.model.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BoardConfig {
    private String boardId;
    private List<BoardStatus> statuses;
    private List<IssueType> issueTypes;
    private List<Priority> priorities;
}
