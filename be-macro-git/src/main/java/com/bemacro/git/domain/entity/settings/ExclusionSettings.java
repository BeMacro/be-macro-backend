package com.bemacro.git.domain.entity.settings;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExclusionSettings {

    private UUID id;

    private String excludedExtensions;

    private String excludedPaths;

    private Integer maxFileSizeKb;

    private Integer maxLinesPerFile;

    private Boolean excludeMergeCommits;

    private Boolean excludeBotCommits;

    private String botPatterns;
}
