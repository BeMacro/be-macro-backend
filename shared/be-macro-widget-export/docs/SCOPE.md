# be-macro-widget-export - Module Scope

## Purpose
Export widget data to external formats (CSV, XLSX). Provides infrastructure to convert widget responses into downloadable files.

## What This Module Does
- Provides `WidgetExportService` for exporting widget data
- Provides `WidgetDataTableAdapter` abstraction for converting WidgetData to tabular format
- Adapts `ChartWidgetData` and `TableWidgetData` to exportable tables
- Fetches widget data via `WidgetDataFetcher` port (implemented by `WidgetRegistryDataFetcher`)
- Supports CSV and XLSX output formats

## What This Module Does NOT Do
- Does NOT contain widget business logic or providers
- Does NOT define widget response types (those are in `be-macro-widget`)
