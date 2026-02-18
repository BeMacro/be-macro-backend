package com.bemacro.git.infrastructure.adapter.persistence.entity.export;

import com.bemacro.widgetexport.domain.entity.AbstractExportHistory;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "git_export_history", indexes = {
        @Index(name = "idx_git_export_history_created_by", columnList = "created_by"),
        @Index(name = "idx_git_export_history_occurred_at", columnList = "occurred_at")
})
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class GitExportHistory extends AbstractExportHistory {
}
