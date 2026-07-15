package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.InviteRepository;
import com.bemacro.organization.domain.entity.Invite;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.InviteJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.InviteJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InvitePersistenceAdapter implements InviteRepository {

    private final InviteJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public Invite save(Invite invite) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(invite)));
    }

    @Override
    public Optional<Invite> findByToken(String token) {
        return jpaRepository.findByToken(token).map(mapper::toDomain);
    }

    @Override
    public Optional<Invite> findByOrganizationIdAndEmail(UUID organizationId, String email) {
        return jpaRepository.findByOrganizationIdAndEmail(organizationId, email).map(mapper::toDomain);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}