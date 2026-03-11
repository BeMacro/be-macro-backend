package com.bemacro.bottleneck.domain.valueobject;

import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Enum defining the types of bottleneck widgets.
 */
@Getter
@AllArgsConstructor
public enum BottleneckWidgetType implements WidgetType {

        BOTTLENECK_HEALTH_SCORE("BOTTLENECK_HEALTH_SCORE", "Health Score",
                        "Displays the overall health score of the repository based on detected bottlenecks.",
                        VisualizationType.SCORECARD),
        BOTTLENECK_SEVERITY_SUMMARY("BOTTLENECK_SEVERITY_SUMMARY", "Severity Summary",
                        "Displays a summary of bottlenecks grouped by severity.", VisualizationType.SCORECARD),
        BOTTLENECK_LIST("BOTTLENECK_LIST", "Bottleneck List",
                        "Displays a list of detected bottlenecks for the analysis.",
                        VisualizationType.TABLE),
        BOTTLENECK_DETAIL("BOTTLENECK_DETAIL", "Bottleneck Detail",
                        "Displays detailed information about a specific bottleneck.", VisualizationType.TABLE),
        BOTTLENECK_AFFECTED_ITEMS("BOTTLENECK_AFFECTED_ITEMS", "Affected Items",
                        "Displays items affected by a specific bottleneck rule.", VisualizationType.TABLE);

        private final String name;
        private final String title;
        private final String description;
        private final VisualizationType visualizationType;

        private static final String NAMESPACE = "BOTTLENECK";

        @Override
        public String getNamespace() {
                return NAMESPACE;
        }

        @Override
        public String getFullType() {
                return NAMESPACE + "." + name;
        }
}
