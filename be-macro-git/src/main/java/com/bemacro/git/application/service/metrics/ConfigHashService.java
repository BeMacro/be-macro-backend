package com.bemacro.git.application.service.metrics;

import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * Service for calculating configuration hash.
 * Used to track which settings were used for metric calculation.
 *
 * @author Ömer Karabaş
 */
@Service
public class ConfigHashService {

    /**
     * Calculates hash from settings that affect metric calculations.
     */
    public String calculateHash(EffectiveAnalysisSettings settings) {
        String input = String.format("%d:%.2f:%.2f:%.2f:%.2f",
                settings.churnThresholdDays(),
                settings.newWorkMultiplier(),
                settings.refactorMultiplier(),
                settings.churnMultiplier(),
                settings.helpOthersMultiplier()
        );
        
        return DigestUtils.md5DigestAsHex(input.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Checks if two hashes match.
     */
    public boolean matches(String hash1, String hash2) {
        if (hash1 == null || hash2 == null) {
            return false;
        }
        return hash1.equals(hash2);
    }
}
