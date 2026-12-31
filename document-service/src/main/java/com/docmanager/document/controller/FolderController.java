package com.docmanager.document.controller;

import com.docmanager.document.dto.FolderRequest;
import com.docmanager.document.dto.FolderResponse;
import com.docmanager.document.service.FolderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.docmanager.document.mapper.ApiMapper.MAPPER;

@RestController
@RequestMapping("/folders")
@RequiredArgsConstructor
public class FolderController {
    private final FolderService folderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FolderResponse create(@Valid @RequestBody FolderRequest request) {
        return MAPPER.toResponse(folderService.create(request.name(), request.parentId()));
    }

    @GetMapping("/{id}")
    public FolderResponse getOne(@PathVariable UUID id) {
        return MAPPER.toResponse(folderService.findById(id));
    }

    @GetMapping
    public List<FolderResponse> getAll() {
        return MAPPER.toFolderResponses(folderService.findAll());
    }

    @GetMapping("/{id}/children")
    public List<FolderResponse> getChildren(@PathVariable UUID id) {
        return MAPPER.toFolderResponses(folderService.findChildren(id));
    }

    @PutMapping("/{id}")
    public FolderResponse update(@PathVariable UUID id, @Valid @RequestBody FolderRequest request) {
        return MAPPER.toResponse(folderService.update(id, request.name(), request.parentId()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        folderService.delete(id);
    }
}
