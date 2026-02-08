package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.valueobject.BottleneckResult;

import java.util.List;

/**
 * Port for persisting bottleneck detection results.
 * Implementing module (e.g. git) persists to its own schema.
 */
public interface BottleneckRepository {

    /**
     * Save a single bottleneck result (e.g. for one PR or commit).
     */
    void save(BottleneckResult result);

    /**
     * Save multiple bottleneck results in batch.
     */
    void saveAll(List<BottleneckResult> results);
}
