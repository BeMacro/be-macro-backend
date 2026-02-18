package com.bemacro.git.infrastructure.adapter.persistence.entity.export;

import com.bemacro.widgetexport.domain.entity.AbstractExportFileContent;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "git_export_file_contents", indexes = {
        @Index(name = "idx_git_export_file_contents_job_id", columnList = "export_job_id", unique = true)
})
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class GitExportFileContent extends AbstractExportFileContent {
}
