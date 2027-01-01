package com.docmanager.document.controller;

import com.docmanager.document.dto.DocumentResponse;
import com.docmanager.document.dto.DocumentSummaryResponse;
import com.docmanager.document.dto.DocumentUpdateRequest;
import com.docmanager.document.entity.Document;
import com.docmanager.document.exception.InvalidRequestException;
import com.docmanager.document.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static com.docmanager.document.mapper.ApiMapper.MAPPER;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestParam MultipartFile file, @RequestParam(required = false) UUID folderId)
            throws IOException {
        return MAPPER.toResponse(documentService.upload(file, folderId));
    }

    @GetMapping("/search")
    public List<DocumentSummaryResponse> search(@RequestParam(defaultValue = "") String q) {
        if (q.isBlank()) {
            throw new InvalidRequestException("Der Suchbegriff darf nicht leer sein");
        }
        return MAPPER.toSummaries(documentService.search(q.trim()));
    }

    @GetMapping("/{id}")
    public DocumentResponse getOne(@PathVariable UUID id) {
        return MAPPER.toResponse(documentService.findById(id));
    }

    /** Liefert das Original-PDF als Download unter dem aktuellen Dateinamen. */
    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable UUID id) {
        Document document = documentService.findById(id);
        Resource file = documentService.loadFile(document);
        ContentDisposition attachment = ContentDisposition.attachment()
                .filename(pdfName(document.getFilename()), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .body(file);
    }

    @GetMapping
    public List<DocumentSummaryResponse> getAll(@RequestParam(required = false) String tag) {
        return MAPPER.toSummaries(tag == null ? documentService.findAll() : documentService.findByTag(tag));
    }

    @PatchMapping("/{id}")
    public DocumentResponse update(@PathVariable UUID id, @Valid @RequestBody DocumentUpdateRequest request) {
        return MAPPER.toResponse(documentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        documentService.delete(id);
    }

    /** Beim Umbenennen kann die Endung verloren gehen, ohne sie lässt sich die Datei schlecht öffnen. */
    private static String pdfName(String filename) {
        return filename.toLowerCase(Locale.ROOT).endsWith(".pdf") ? filename : filename + ".pdf";
    }
}
