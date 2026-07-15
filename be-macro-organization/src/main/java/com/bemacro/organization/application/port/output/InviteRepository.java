package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.Invite;

import java.util.Optional;
import java.util.UUID;

public interface InviteRepository {

    Invite save(Invite invite);

    Optional<Invite> findByToken(String token);

    Optional<Invite> findByOrganizationIdAndEmail(UUID organizationId, String email);

    void deleteById(UUID id);
}