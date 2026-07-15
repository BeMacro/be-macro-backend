package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.infrastructure.adapter.persistence.mapper.AccessDataAccessMapper;
import com.bemacro.access.infrastructure.adapter.persistence.repository.RoleAssignmentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RoleAssignmentPersistenceAdapter implements AccessRoleAssignmentRepository {

    private final RoleAssignmentJpaRepository jpaRepository;
    private final AccessDataAccessMapper mapper;

    @Override
    public RoleAssignment save(RoleAssignment assignment) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(assignment)));
    }

    @Override
    public Optional<RoleAssignment> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<RoleAssignment> findByPrincipal(String principalType, UUID principalId) {
        return jpaRepository.findByPrincipalTypeAndPrincipalId(principalType, principalId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<RoleAssignment> findByScope(String scopeType, UUID scopeId) {
        return jpaRepository.findByScopeTypeAndScopeId(scopeType, scopeId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<RoleAssignment> findByRoleId(UUID roleId) {
        return jpaRepository.findByRoleId(roleId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
