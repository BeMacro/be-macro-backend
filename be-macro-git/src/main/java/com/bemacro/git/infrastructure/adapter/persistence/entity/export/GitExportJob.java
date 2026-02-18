package com.bemacro.git.infrastructure.adapter.persistence.entity.export;

import com.bemacro.widgetexport.domain.entity.AbstractExportJob;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "git_export_jobs", indexes = {
        @Index(name = "idx_git_export_jobs_created_by", columnList = "created_by"),
        @Index(name = "idx_git_export_jobs_status", columnList = "status"),
        @Index(name = "idx_git_export_jobs_analysis_id", columnList = "analysis_id")
})
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class GitExportJob extends AbstractExportJob {
}
