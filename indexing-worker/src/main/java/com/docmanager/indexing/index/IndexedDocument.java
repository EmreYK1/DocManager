package com.docmanager.indexing.index;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.WriteTypeHint;

/** Eintrag im Suchindex. Fehlt der Index, legt Spring Data ihn beim Start an. */
@Document(
        indexName = "#{@environment.getProperty('app.elasticsearch.index')}",
        writeTypeHint = WriteTypeHint.FALSE,
        storeIdInSource = false)
public record IndexedDocument(
        @Id String id,
        @Field(type = FieldType.Text) String filename,
        @Field(type = FieldType.Text) String content) {}
