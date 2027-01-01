-- Tags werden eigene Datensätze, die sich mehrere Dokumente teilen. Vorhandene Tags bleiben erhalten.
create table tags (
    id   uuid primary key,
    name varchar(50) not null unique
);

insert into tags (id, name)
select gen_random_uuid(), tag
from (select distinct tag from document_tags) as vorhandene;

alter table document_tags add column tag_id uuid references tags (id);

update document_tags
set tag_id = tags.id
from tags
where tags.name = document_tags.tag;

-- Mit der Spalte tag entfällt auch der alte Primärschlüssel (document_id, tag)
alter table document_tags drop column tag;
alter table document_tags add primary key (document_id, tag_id);

create index document_tags_tag_id_idx on document_tags (tag_id);
