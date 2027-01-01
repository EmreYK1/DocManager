-- Tags eines Dokuments. Jeder Tag kommt pro Dokument nur einmal vor.
create table document_tags (
    document_id uuid not null references documents (id),
    tag         varchar(50) not null,
    primary key (document_id, tag)
);
