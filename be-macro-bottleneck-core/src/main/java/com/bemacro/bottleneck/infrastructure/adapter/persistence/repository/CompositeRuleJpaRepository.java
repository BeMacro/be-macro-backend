package com.bemacro.bottleneck.infrastructure.adapter.persistence.repository;

import com.bemacro.bottleneck.domain.entity.CompositeRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CompositeRuleJpaRepository extends JpaRepository<CompositeRule, UUID> {

    List<CompositeRule> findByEnabled(boolean enabled);

    List<CompositeRule> findByDomain(String domain);

    boolean existsByNameAndDomain(String name, String domain);
}
