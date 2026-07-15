package com.bemacro.access.infrastructure;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * REST security integration tests.
 * Tests 401/403 responses for unauthenticated/unauthorized requests.
 */
class RestSecurityTest {

    @Nested
    @DisplayName("HTTP 401 - Unauthenticated")
    class Unauthenticated {

        @Test
        @DisplayName("Request without JWT should return 401")
        @Disabled("Requires full Spring context with SecurityConfig in JWT mode")
        void noJwt_shouldReturn401() {
            // GET /api/v1/organizations
            // Without Authorization header
            // Expected: 401 Unauthorized
        }
    }

    @Nested
    @DisplayName("HTTP 403 - Forbidden")
    class Forbidden {

        @Test
        @DisplayName("Request without required permission should return 403")
        @Disabled("Requires full Spring context with SecurityConfig in JWT mode")
        void noPermission_shouldReturn403() {
            // POST /api/v1/organizations
            // With valid JWT but without organization.manage capability
            // Expected: 403 Forbidden
        }
    }

    @Nested
    @DisplayName("Simulator = Production evaluator equivalence")
    class SimulatorEquivalence {

        @Test
        @DisplayName("Simulate and check should return identical results")
        @Disabled("Requires full Spring context")
        void simulateAndCheck_shouldMatch() {
            // POST /api/v1/authorization/simulate with the same parameters
            // as POST /api/v1/authorization/check should return the same result
        }
    }
}
