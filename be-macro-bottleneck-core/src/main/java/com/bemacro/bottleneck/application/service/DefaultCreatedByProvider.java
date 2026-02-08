package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.port.input.CreatedByProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Default implementation: returns "system". A module can provide its own bean to use current user.
 */
@Component
@Qualifier("defaultCreatedByProvider")
public class DefaultCreatedByProvider implements CreatedByProvider {

    @Override
    public String getCreatedBy() {
        return "system";
    }
}
