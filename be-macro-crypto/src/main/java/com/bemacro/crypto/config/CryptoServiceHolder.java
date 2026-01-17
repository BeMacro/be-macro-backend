package com.bemacro.crypto.config;

import com.bemacro.crypto.service.CryptoService;
import org.springframework.stereotype.Component;

/**
 * Holder class that provides static access to CryptoService.
 * This is necessary because JPA AttributeConverters are not Spring-managed beans,
 * so we cannot directly inject dependencies into them.
 *
 * <p>This class is initialized by Spring during application startup and stores
 * a reference to the CryptoService that can be accessed statically by converters.</p>
 */
@Component
public class CryptoServiceHolder {

    private static CryptoService cryptoService;

    public CryptoServiceHolder(CryptoService cryptoService) {
        CryptoServiceHolder.cryptoService = cryptoService;
    }

    /**
     * Get the CryptoService instance.
     *
     * @return the CryptoService, or null if not yet initialized
     */
    public static CryptoService getCryptoService() {
        return cryptoService;
    }
}
