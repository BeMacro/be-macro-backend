package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class ExternalIdentity {

    private UUID id;

    private User user;

    private String providerType;

    private String externalSubject;
}

