package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.domain.constant.CommitField;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class CommitJpaRepositoryImpl implements CommitJpaRepositoryCustom {

    private final EntityManager entityManager;

    public CommitJpaRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Set<String> findShas(Specification<CommitJpaEntity> spec) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<String> query = cb.createQuery(String.class);
        Root<CommitJpaEntity> root = query.from(CommitJpaEntity.class);
        query.select(root.get(CommitField.SHA.getCode()));
        if (spec != null) {
            Predicate predicate = spec.toPredicate(root, query, cb);
            if (predicate != null) {
                query.where(predicate);
            }
        }
        TypedQuery<String> typedQuery = entityManager.createQuery(query);
        return typedQuery.getResultList().stream().collect(Collectors.toSet());
    }
}
