-- Datasource relations (links between datasources and related entities)
CREATE TABLE datasource_relations (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    datasource_id UUID NOT NULL,
    related_entity_id UUID NOT NULL,
    related_entity_type VARCHAR(100) NOT NULL
);

CREATE INDEX idx_datasource_relations_datasource ON datasource_relations (datasource_id);
CREATE INDEX idx_datasource_relations_related_entity ON datasource_relations (related_entity_id, related_entity_type);