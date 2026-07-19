package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import com.bemacro.organization.application.port.output.AuditLogRepository;
import com.bemacro.organization.application.port.output.AuditLogWriter;
import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.AuditLogJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.AuditLogJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AuditLogPersistenceAdapter implements AuditLogWriter, AuditLogRepository {

    private final AuditLogJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public void write(AuditLog entry) {
        jpaRepository.save(mapper.toJpaEntity(entry));
    }

    @Override
    public PortPage<AuditLog> findByOrganizationId(UUID organizationId, PortPageable portPageable) {
        Pageable springPageable = toSpringPageable(portPageable);
        Page<AuditLogJpaEntity> springPage = jpaRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId, springPageable);
        return PortPage.<AuditLog>builder()
                .content(springPage.getContent().stream().map(mapper::toDomain).toList())
                .page(springPage.getNumber())
                .size(springPage.getSize())
                .totalElements(springPage.getTotalElements())
                .totalPages(springPage.getTotalPages())
                .hasNext(springPage.hasNext())
                .hasPrevious(springPage.hasPrevious())
                .build();
    }

    private static Pageable toSpringPageable(PortPageable portPageable) {
        if (Objects.isNull(portPageable) || !portPageable.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize());
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(portPageable.getPage(), portPageable.getSize(),
                Sort.by(direction, portPageable.getSortField()));
    }
}
