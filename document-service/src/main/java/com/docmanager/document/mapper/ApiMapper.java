package com.docmanager.document.mapper;

import com.docmanager.document.dto.CommentResponse;
import com.docmanager.document.dto.DocumentResponse;
import com.docmanager.document.dto.DocumentSummaryResponse;
import com.docmanager.document.dto.FolderResponse;
import com.docmanager.document.entity.Comment;
import com.docmanager.document.entity.Document;
import com.docmanager.document.entity.Folder;
import com.docmanager.document.entity.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/** Wandelt Entities in Antworten um. Den Code dazu erzeugt MapStruct beim Kompilieren. */
@Mapper
public interface ApiMapper {

    ApiMapper MAPPER = Mappers.getMapper(ApiMapper.class);

    @Mapping(target = "folderId", source = "folder.id")
    DocumentResponse toResponse(Document document);

    @Mapping(target = "folderId", source = "folder.id")
    DocumentSummaryResponse toSummary(Document document);

    List<DocumentSummaryResponse> toSummaries(List<Document> documents);

    default String toName(Tag tag) {
        return tag.getName();
    }

    @Mapping(target = "documentId", source = "document.id")
    CommentResponse toResponse(Comment comment);

    List<CommentResponse> toCommentResponses(List<Comment> comments);

    @Mapping(target = "parentId", source = "parent.id")
    FolderResponse toResponse(Folder folder);

    List<FolderResponse> toFolderResponses(List<Folder> folders);
}
