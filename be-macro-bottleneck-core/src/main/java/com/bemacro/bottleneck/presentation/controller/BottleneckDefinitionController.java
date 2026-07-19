package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.service.BottleneckDefinitionService;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * REST controller for bottleneck type definitions (title, description, category, suggested action).
 * Data is provided by implementing modules via BottleneckDefinitionProvider; core only aggregates.
 */
@RestController
@RequestMapping("/api/v1/bottleneck")
@RequiredArgsConstructor
public class BottleneckDefinitionController {

    private final BottleneckDefinitionService definitionService;

    @GetMapping("/definitions")
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<BottleneckTypeDefinitionDto>> getDefinitions(
            @RequestParam(required = false) String locale) {
        Locale loc = StringUtils.isNotBlank(locale) ? Locale.forLanguageTag(locale) : null;
        List<BottleneckTypeDefinitionDto> definitions = definitionService.getAllDefinitions(loc);
        return ApiResponse.success(definitions);
    }
}