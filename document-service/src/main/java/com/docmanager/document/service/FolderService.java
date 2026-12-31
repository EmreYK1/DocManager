package com.docmanager.document.service;

import com.docmanager.document.entity.Folder;
import com.docmanager.document.repository.FolderRepository;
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
public class FolderService {

    private final FolderRepository folderRepository;

    public Folder create(String name, UUID parentId) {
        return folderRepository.save(new Folder(name, findParent(parentId)));
    }

    @Transactional(readOnly = true)
    public Folder findById(UUID id) {
        return folderRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordner nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public List<Folder> findAll() {
        return folderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Folder> findChildren(UUID parentId) {
        return folderRepository.findByParent(findById(parentId));
    }

    public Folder update(UUID id, String name, UUID parentId) {
        Folder folder = findById(id);
        folder.moveTo(findParent(parentId));
        folder.setName(name);
        return folder;
    }

    public void delete(UUID id) {
        folderRepository.delete(findById(id));
    }

    private Folder findParent(UUID parentId) {
        return parentId != null ? findById(parentId) : null;
    }
}
