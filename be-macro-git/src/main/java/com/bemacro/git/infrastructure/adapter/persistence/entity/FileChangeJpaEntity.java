package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.domain.valueobject.constants.ChangeType;
import com.bemacro.git.infrastructure.adapter.persistence.converter.ChangedLineListJsonConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for file changes.
 * Maps to the 'file_changes' table with JSONB for line-level data.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "file_changes", indexes = {
        @Index(name = "idx_file_change_commit", columnList = "commit_sha"),
        @Index(name = "idx_file_change_path", columnList = "file_path")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileChangeJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "commit_sha", length = 40, nullable = false)
    private String commitSha;

    @Column(name = "file_path", length = 1000, nullable = false)
    private String filePath;

    @Column(name = "change_type", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private ChangeType changeType;

    /**
     * Old file path for RENAME operations.
     */
    @Column(name = "old_file_path", length = 1000)
    private String oldFilePath;

    /**
     * Line-level changes stored as JSONB.
     * Contains full blame data for each changed line.
     */
    @Column(name = "changed_lines", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ChangedLineListJsonConverter.class)
    @Builder.Default
    private List<ChangedLineJson> changedLines = new ArrayList<>();

    @Column(name = "created_at")
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = Instant.now();
    }

    /**
     * JSON structure for ChangedLine.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChangedLineJson {
        private int lineNumber;
        private String type; // NEW, DELETED, MODIFIED
        private LineBlameStateJson previousState;
        private LineBlameStateJson currentState;
    }

    /**
     * JSON structure for LineBlameState.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LineBlameStateJson {
        private String content;
        private String authorEmail;
        private String commitSha;
        private Instant commitDate;
    }
}
