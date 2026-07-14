package com.bemacro.bottleneck.infrastructure.adapter.persistence.mapper;

import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.ConditionGroup;
import com.bemacro.bottleneck.domain.entity.RuleCondition;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.AtomicRuleJpaEntity;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.CompositeRuleJpaEntity;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.ConditionGroupJpaEntity;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.RuleConditionJpaEntity;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.RuleSelectionJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BottleneckDataAccessMapper {

    AtomicRuleJpaEntity toJpaEntity(AtomicRule domain);

    AtomicRule toDomain(AtomicRuleJpaEntity entity);

    CompositeRuleJpaEntity toJpaEntity(CompositeRule domain);

    CompositeRule toDomain(CompositeRuleJpaEntity entity);

    @Mapping(target = "compositeRule", ignore = true)
    @Mapping(target = "parentGroup", ignore = true)
    ConditionGroupJpaEntity toJpaEntity(ConditionGroup domain);

    @Mapping(target = "compositeRule", ignore = true)
    @Mapping(target = "parentGroup", ignore = true)
    ConditionGroup toDomain(ConditionGroupJpaEntity entity);

    @Mapping(target = "conditionGroup", ignore = true)
    RuleConditionJpaEntity toJpaEntity(RuleCondition domain);

    @Mapping(target = "conditionGroup", ignore = true)
    RuleCondition toDomain(RuleConditionJpaEntity entity);

    RuleSelectionJpaEntity toJpaEntity(RuleSelection domain);

    RuleSelection toDomain(RuleSelectionJpaEntity entity);

    default CompositeRuleJpaEntity toJpaEntityWithRelations(CompositeRule domain) {
        CompositeRuleJpaEntity jpa = toJpaEntity(domain);
        if (jpa.getConditionGroups() != null) {
            for (ConditionGroupJpaEntity group : jpa.getConditionGroups()) {
                group.setCompositeRule(jpa);
                setConditionGroupRelations(group);
            }
        }
        return jpa;
    }

    default void setConditionGroupRelations(ConditionGroupJpaEntity group) {
        if (group.getConditions() != null) {
            for (RuleConditionJpaEntity condition : group.getConditions()) {
                condition.setConditionGroup(group);
            }
        }
        if (group.getNestedGroups() != null) {
            for (ConditionGroupJpaEntity nested : group.getNestedGroups()) {
                nested.setParentGroup(group);
                nested.setCompositeRule(group.getCompositeRule());
                setConditionGroupRelations(nested);
            }
        }
    }
}
