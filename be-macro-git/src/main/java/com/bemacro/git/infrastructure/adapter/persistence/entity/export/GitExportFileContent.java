package com.bemacro.git.infrastructure.adapter.persistence.entity.export;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Entity
@Table(name = "git_export_file_contents", indexes = {
        @Index(name = "idx_git_export_file_contents_job_id", columnList = "export_job_id", unique = true)
})
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class GitExportFileContent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "export_job_id", nullable = false, unique = true)
    private UUID exportJobId;

    @Lob
    @Column(name = "file_data", nullable = false)
    private byte[] fileData;
}