package com.bemacro.widgetexport.domain.entity;

import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public abstract class AbstractExportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "export_job_id", nullable = false)
    private UUID exportJobId;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(name = "widget_type", nullable = false)
    private String widgetType;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false)
    private ExportFormat format;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExportStatus status;

    @Column(name = "row_count")
    private Integer rowCount;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;
}
