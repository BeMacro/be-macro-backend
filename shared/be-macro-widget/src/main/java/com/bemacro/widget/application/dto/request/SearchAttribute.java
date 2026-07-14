package com.bemacro.widget.application.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchAttribute {
    private String attributeName; // e.g. "author"
    private String searchKey;     // e.g. "John"
}
