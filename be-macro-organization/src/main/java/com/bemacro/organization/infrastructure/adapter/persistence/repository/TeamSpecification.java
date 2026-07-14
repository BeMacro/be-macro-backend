package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class TeamSpecification {

    private TeamSpecification() {
    }

    public static Specification<TeamJpaEntity> withOrganizationId(UUID organizationId) {
        return (root, query, cb) -> cb.equal(root.get("organization").get("id"), organizationId);
    }

    public static Specification<TeamJpaEntity> withNameContaining(String search) {
        if (StringUtils.isBlank(search)) {
            return null;
        }
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase().trim() + "%");
    }

    public static Specification<TeamJpaEntity> withLevelId(UUID levelId) {
        if (levelId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("level").get("id"), levelId);
    }

    public static Specification<TeamJpaEntity> withIsExternal(Boolean isExternal) {
        if (isExternal == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("isExternal"), isExternal);
    }
}
