package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.bemacro.widget.model.response.TableWidgetData.ColumnDef;

/**
 * Table widget provider for specification items.
 * Supports pagination, sorting, and filtering.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationItemListWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    public SpecificationItemListWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPECIFICATION_ITEM_LIST;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        // Fetch all items
        List<SpecificationItem> items = fetchItems(request);

        // Apply filters
        items = applyFilters(items, request);

        // Get total count before pagination
        int totalCount = items.size();

        // Apply sorting
        items = applySorting(items, request);

        // Apply pagination
        items = applyItemPagination(items, request);

        // Convert to rows
        List<Map<String, Object>> rows = items.stream()
                .map(this::itemToRow)
                .collect(Collectors.toList());

        log.debug("SpecificationItemList: analysisId={}, total={}, returned={}",
                request.getAnalysisId(), totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getFullType())
                .title(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getTitle())
                .description(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                column("key", "Key", true),
                column("title", "Title", true),
                column("type", "Type", true),
                column("state", "State", true),
                column("phase", "Phase", true),
                column("assignee", "Assignee", true),
                column("storyPoints", "Story Points", true),
                column("cycleTimeDays", "Cycle Time (days)", true),
                column("leadTimeDays", "Lead Time (days)", true),
                column("isDefect", "Is Defect", true),
                column("priority", "Priority", true),
                column("regressionCount", "Regressions", true),
                column("createdAt", "Created", true),
                column("updatedAt", "Updated", true)
        );
    }

    private ColumnDef column(String key, String title, boolean sortable) {
        return ColumnDef.builder()
                .key(key)
                .dataIndex(key)
                .title(title)
                .sorter(sortable)
                .build();
    }
}
