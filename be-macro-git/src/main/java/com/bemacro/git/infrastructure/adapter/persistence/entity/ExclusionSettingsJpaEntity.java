package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "exclusion_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExclusionSettingsJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "excluded_extensions", length = 1000)
    private String excludedExtensions;

    @Column(name = "excluded_paths", length = 2000)
    private String excludedPaths;

    @Column(name = "max_file_size_kb")
    private Integer maxFileSizeKb;

    @Column(name = "max_lines_per_file")
    private Integer maxLinesPerFile;

    @Column(name = "exclude_merge_commits")
    private Boolean excludeMergeCommits;

    @Column(name = "exclude_bot_commits")
    private Boolean excludeBotCommits;

    @Column(name = "bot_patterns", length = 500)
    private String botPatterns;
}
