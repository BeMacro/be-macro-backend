package com.bemacro.crypto.service;

import com.bemacro.crypto.config.CryptoProperties;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;

/**
 * Service for encrypting and decrypting sensitive data using AES-256 GCM.
 */
@Service
public class CryptoService {

    private final TextEncryptor encryptor;
    private final boolean enabled;

    public CryptoService(CryptoProperties properties) {
        this.enabled = properties.isEnabled();

        if (enabled) {
            // AES-256 GCM - stronger encryption
            this.encryptor = Encryptors.delux(properties.getPassword(), properties.getSalt());
        } else {
            // No-op encryptor when disabled
            this.encryptor = new NoOpTextEncryptor();
        }
    }

    /**
     * Encrypts the given plain text.
     *
     * @param plainText the text to encrypt
     * @return encrypted text (hex encoded), or original text if encryption is disabled
     */
    public String encrypt(String plainText) {
        if (StringUtils.isEmpty(plainText)) {
            return plainText;
        }
        return encryptor.encrypt(plainText);
    }

    /**
     * Decrypts the given encrypted text.
     *
     * @param encryptedText the text to decrypt
     * @return decrypted plain text, or original text if encryption is disabled
     */
    public String decrypt(String encryptedText) {
        if (StringUtils.isEmpty(encryptedText)) {
            return encryptedText;
        }
        return encryptor.decrypt(encryptedText);
    }

    /**
     * @return true if encryption is enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * No-operation encryptor for when encryption is disabled.
     */
    private static class NoOpTextEncryptor implements TextEncryptor {
        @Override
        public String encrypt(String text) {
            return text;
        }

        @Override
        public String decrypt(String encryptedText) {
            return encryptedText;
        }
    }
}
