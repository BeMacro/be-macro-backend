package com.bemacro.datasource.infrastructure.adapter.persistence.converter;

import com.bemacro.datasource.infrastructure.config.CryptoProperties;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;

/**
 * JPA AttributeConverter for transparent encryption/decryption of sensitive entity attributes.
 *
 * <p>Uses AES-256 GCM via Spring Security's {@link Encryptors#delux(String, String)}.
 * Ciphertext is prefixed with {@code {v1}} for future migration support. Legacy ciphertext
 * without the prefix is transparently decrypted for backward compatibility.</p>
 */
@Component
@Converter(autoApply = false)
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    static final String CURRENT_VERSION = "v1";
    static final String VERSION_PREFIX = "{" + CURRENT_VERSION + "}";

    private final TextEncryptor encryptor;

    public EncryptedStringConverter(CryptoProperties properties) {
        this.encryptor = Encryptors.delux(properties.secretKey(), properties.salt());
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (StringUtils.isBlank(attribute)) {
            return attribute;
        }
        return VERSION_PREFIX + encryptor.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (StringUtils.isBlank(dbData)) {
            return dbData;
        }
        if (dbData.startsWith(VERSION_PREFIX)) {
            return encryptor.decrypt(dbData.substring(VERSION_PREFIX.length()));
        }
        // Legacy ciphertext without version prefix — decrypt directly for backward compatibility
        return encryptor.decrypt(dbData);
    }
}