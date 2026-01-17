package com.bemacro.crypto.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for encryption.
 *
 * <p>Example configuration:</p>
 * <pre>
 * bemacro:
 *   crypto:
 *     password: ${CRYPTO_PASSWORD:defaultDevPassword123!}
 *     salt: ${CRYPTO_SALT:deadbeef12345678}
 * </pre>
 */
@ConfigurationProperties(prefix = "bemacro.crypto")
public class CryptoProperties {

    /**
     * Password used for key derivation.
     * Should be set via environment variable in production.
     */
    private String password = "defaultDevPassword123!";

    /**
     * Salt used for key derivation (hex encoded, at least 8 bytes / 16 hex chars).
     * Should be set via environment variable in production.
     */
    private String salt = "deadbeef12345678";

    /**
     * Whether encryption is enabled. If false, data is stored as-is.
     * Useful for debugging or migration scenarios.
     */
    private boolean enabled = true;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
