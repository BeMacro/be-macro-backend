package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.exception.Assert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleAssignmentService {

    private final AccessRoleAssignmentRepository assignmentRepository;

    public RoleAssignment assign(UUID roleId, String principalType, UUID principalId,
                                  String scopeType, UUID scopeId, UUID grantedBy) {
        RoleAssignment assignment = new RoleAssignment();
        assignment.setRoleId(roleId);
        assignment.setPrincipalType(principalType);
        assignment.setPrincipalId(principalId);
        assignment.setScopeType(scopeType);
        assignment.setScopeId(scopeId);
        assignment.setGrantedBy(grantedBy);
        assignment.setGrantedAt(Instant.now());
        return assignmentRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public RoleAssignment findById(UUID id) {
        return Assert.requirePresent(assignmentRepository.findById(id),
                AccessErrorCode.ROLE_ASSIGNMENT_NOT_FOUND, "access.error.roleAssignmentNotFound");
    }

    @Transactional(readOnly = true)
    public List<RoleAssignment> findByPrincipal(String principalType, UUID principalId) {
        return assignmentRepository.findByPrincipal(principalType, principalId);
    }

    @Transactional(readOnly = true)
    public List<RoleAssignment> findByScope(String scopeType, UUID scopeId) {
        return assignmentRepository.findByScope(scopeType, scopeId);
    }

    public void unassign(UUID id) {
        findById(id);
        assignmentRepository.deleteById(id);
    }
}
