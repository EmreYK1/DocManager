package com.docmanager.document.service;

import com.docmanager.document.entity.Comment;
import com.docmanager.document.entity.Document;
import com.docmanager.document.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final DocumentService documentService;

    public Comment save(UUID documentId, String content, String author) {
        Document document = documentService.findById(documentId);
        return commentRepository.save(new Comment(content, author, document));
    }

    /** Ein Kommentar ist nur über das Dokument erreichbar, zu dem er gehört. */
    @Transactional(readOnly = true)
    public Comment findById(UUID documentId, UUID id) {
        return commentRepository
                .findById(id)
                .filter(comment -> comment.getDocument().getId().equals(documentId))
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kommentar nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public List<Comment> findByDocument(UUID documentId) {
        return commentRepository.findByDocument(documentService.findById(documentId));
    }

    public Comment update(UUID documentId, UUID id, String newContent) {
        Comment comment = findById(documentId, id);
        comment.setContent(newContent);
        return comment;
    }

    public void delete(UUID documentId, UUID id) {
        commentRepository.delete(findById(documentId, id));
    }
}
