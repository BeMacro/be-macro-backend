package com.bemacro.git.application.port.output;

import java.util.List;

public interface DatasourceProvider {
    List<DatasourceInfo> getActiveDatasources();
}
