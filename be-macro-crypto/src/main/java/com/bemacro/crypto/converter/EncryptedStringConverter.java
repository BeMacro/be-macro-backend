package com.bemacro.crypto.converter;

import com.bemacro.crypto.config.CryptoServiceHolder;
import com.bemacro.crypto.service.CryptoService;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * JPA AttributeConverter for transparent encryption/decryption of entity attributes.
 */
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }

        CryptoService cryptoService = CryptoServiceHolder.getCryptoService();
        if (cryptoService == null) {
            // Fallback during tests or when context not fully loaded
            return attribute;
        }

        return cryptoService.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }

        CryptoService cryptoService = CryptoServiceHolder.getCryptoService();
        if (cryptoService == null) {
            // Fallback during tests or when context not fully loaded
            return dbData;
        }

        return cryptoService.decrypt(dbData);
    }
}
