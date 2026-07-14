package com.bemacro.git.domain.entity.settings;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrSettings {

    private UUID id;

    private Integer smallPrLines;

    private Integer mediumPrMaxLines;

    private Integer largePrLines;

    private Integer firstReviewTargetHours;

    private Integer mergeTimeTargetHours;

    private Boolean includeDraftPrs;

    private Boolean includeClosedPrs;
}
