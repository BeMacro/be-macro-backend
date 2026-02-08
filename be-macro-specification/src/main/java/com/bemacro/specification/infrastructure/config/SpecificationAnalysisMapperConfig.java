package com.bemacro.specification.infrastructure.config;

import com.bemacro.specification.infrastructure.mapper.SpecificationAnalysisMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpecificationAnalysisMapperConfig {

    @Bean
    @ConditionalOnMissingBean
    public SpecificationAnalysisMapper specificationAnalysisMapper() {
        return Mappers.getMapper(SpecificationAnalysisMapper.class);
    }
}
