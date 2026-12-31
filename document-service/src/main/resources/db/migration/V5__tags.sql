create table tags (
    id   uuid primary key,
    name varchar(50) not null
);

-- „Rechnung“ und „rechnung“ sind derselbe Tag
create unique index tags_name_key on tags (upper(name));

create table document_tags (
    document_id uuid not null references documents (id),
    tag_id      uuid not null references tags (id),
    primary key (document_id, tag_id)
);

create index document_tags_tag_id_idx on document_tags (tag_id);
