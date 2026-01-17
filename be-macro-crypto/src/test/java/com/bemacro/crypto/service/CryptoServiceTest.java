package com.bemacro.crypto.service;

import com.bemacro.crypto.config.CryptoProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    private CryptoService cryptoService;

    @BeforeEach
    void setUp() {
        CryptoProperties properties = new CryptoProperties();
        properties.setPassword("testPassword123!");
        properties.setSalt("deadbeefdeadbeef"); // Valid hex string
        properties.setEnabled(true);

        cryptoService = new CryptoService(properties);
    }

    @Test
    void encrypt_WhenEnabled_ShouldEncryptAndDecrypt() {
        String original = "secret-token-value";
        String encrypted = cryptoService.encrypt(original);

        assertNotNull(encrypted);
        assertNotEquals(original, encrypted);

        String decrypted = cryptoService.decrypt(encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    void encrypt_WhenDisabled_ShouldReturnOriginal() {
        CryptoProperties properties = new CryptoProperties();
        properties.setEnabled(false);
        CryptoService disabledService = new CryptoService(properties);

        String original = "secret-token-value";
        String encrypted = disabledService.encrypt(original);

        assertEquals(original, encrypted);
        assertEquals(original, disabledService.decrypt(encrypted));
    }
}
