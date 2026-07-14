package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.application.dto.DatasourceInfo;

import java.util.List;

public interface DatasourceProvider {
    List<DatasourceInfo> getActiveDatasources();
}
