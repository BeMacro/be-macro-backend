package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.OrganizationQueryPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrganizationQueryPersistenceAdapter implements OrganizationQueryPort {

    private final EntityManager entityManager;

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> findDescendantTeamIds(UUID teamId) {
        Query query = entityManager.createNativeQuery(
            "SELECT team_id FROM team_ancestors WHERE ancestor_id = :teamId AND depth > 0");
        query.setParameter("teamId", teamId);
        return ((java.util.List<java.util.UUID>) query.getResultList()).stream().collect(Collectors.toSet());
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> findAncestorTeamIds(UUID teamId) {
        Query query = entityManager.createNativeQuery(
            "SELECT ancestor_id FROM team_ancestors WHERE team_id = :teamId AND depth > 0");
        query.setParameter("teamId", teamId);
        return ((java.util.List<java.util.UUID>) query.getResultList()).stream().collect(Collectors.toSet());
    }

    @Override
    @SuppressWarnings("unchecked")
    public Integer findTeamDepthLevel(UUID teamId) {
        Query query = entityManager.createNativeQuery(
            "SELECT depth_level FROM teams WHERE id = :teamId");
        query.setParameter("teamId", teamId);
        List<Object> result = query.getResultList();
        return result.isEmpty() ? null : ((Number) result.get(0)).intValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> findSiblingTeamIds(UUID teamId) {
        Query parentQuery = entityManager.createNativeQuery(
            "SELECT parent_team_id FROM teams WHERE id = :teamId");
        parentQuery.setParameter("teamId", teamId);
        List<Object> parentResult = parentQuery.getResultList();
        if (parentResult.isEmpty() || Objects.isNull(parentResult.get(0))) return Collections.emptySet();

        UUID parentId = (UUID) parentResult.get(0);
        Query query = entityManager.createNativeQuery(
            "SELECT id FROM teams WHERE parent_team_id = :parentId AND id != :teamId");
        query.setParameter("parentId", parentId);
        query.setParameter("teamId", teamId);
        return ((List<UUID>) query.getResultList()).stream().collect(Collectors.toSet());
    }

    @Override
    public boolean areTeamsInSameOrganization(UUID teamId1, UUID teamId2) {
        Query query = entityManager.createNativeQuery(
            "SELECT COUNT(*) FROM teams t1 JOIN teams t2 ON t1.org_id = t2.org_id WHERE t1.id = :teamId1 AND t2.id = :teamId2");
        query.setParameter("teamId1", teamId1);
        query.setParameter("teamId2", teamId2);
        return ((Number) query.getSingleResult()).intValue() > 0;
    }

    @Override
    public UUID findRootTeamId(UUID teamId) {
        Query query = entityManager.createNativeQuery(
            "SELECT ta.ancestor_id FROM team_ancestors ta JOIN teams t ON t.id = ta.ancestor_id " +
            "WHERE ta.team_id = :teamId AND t.parent_team_id IS NULL");
        query.setParameter("teamId", teamId);
        List<Object> result = query.getResultList();
        return result.isEmpty() ? teamId : (UUID) result.get(0);
    }

    @Override
    public UUID findTeamOrganizationId(UUID teamId) {
        Query query = entityManager.createNativeQuery(
            "SELECT org_id FROM teams WHERE id = :teamId");
        query.setParameter("teamId", teamId);
        List<Object> result = query.getResultList();
        return result.isEmpty() ? null : (UUID) result.get(0);
    }
}
