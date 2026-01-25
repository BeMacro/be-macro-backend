package com.bemacro.settings.infrastructure.adapter.persistence.repository;

import com.bemacro.settings.domain.entity.CompositeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CompositeRuleJpaRepository extends JpaRepository<CompositeRule, UUID> {

    List<CompositeRule> findByEnabled(boolean enabled);

    @Query("SELECT cr FROM CompositeRule cr LEFT JOIN FETCH cr.conditionGroups WHERE cr.id = :id")
    Optional<CompositeRule> findByIdWithGroups(UUID id);
}
