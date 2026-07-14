package com.bemacro.widget.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Value;

import java.util.List;
import java.util.Map;

/**
 * Represents a list of rich content cards (e.g., User Profiles, Task Cards).
 * Unlike Table, this is intended for Grid views.
 */
@Value
@Builder
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class CardListWidgetData implements WidgetData {

    // List of card objects. Each map represents a card.
    // Common keys: title, description, avatar, actions
    private List<Map<String, Object>> cards;

    private long total; // For pagination
}
