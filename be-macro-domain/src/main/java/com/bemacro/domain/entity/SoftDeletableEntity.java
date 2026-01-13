package com.bemacro.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.Where;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@MappedSuperclass
@SQLDelete(sql = "UPDATE {h-table} SET enabled = false, deleted_at = NOW(), deleted_by = ? WHERE id = ? AND version = ?")
// @Where(clause = "enabled = true") // Hibernate 6.3+ deprecated @Where, but
// useful for soft delete
public abstract class SoftDeletableEntity extends AuditableEntity {

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;
}
