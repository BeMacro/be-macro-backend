package com.bemacro.integration.azure.specification.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AzureIterationDTO {

    private String id;
    private String name;
    private String path;
    private String url;
    private AzureIterationAttributes attributes;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AzureIterationAttributes {
        private Instant startDate;
        private Instant finishDate;
        private String timeFrame;
    }
}
