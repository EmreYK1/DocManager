-- Zugriffe pro System, Tag und Dokument. Bewusst ohne Fremdschlüssel auf documents: Die Zahlen bleiben
-- gültig, wenn ein Dokument gelöscht wird, und der Batch hängt nicht am Schema des document-service.
create table access_statistics (
    source       varchar(100) not null,
    access_date  date not null,
    document_id  uuid not null,
    access_count integer not null check (access_count > 0),
    primary key (source, access_date, document_id)
);
