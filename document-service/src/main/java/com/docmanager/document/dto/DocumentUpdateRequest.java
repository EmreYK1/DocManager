package com.docmanager.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

/**
 * PATCH-Semantik: alle Felder optional. Den Status setzt nur die Texterkennung.
 *
 * @param tags ersetzt alle bisherigen Tags, eine leere Liste entfernt sie
 */
public record DocumentUpdateRequest(
        @Size(max = 255) String filename,
        UUID folderId,
        boolean clearFolder,
        Set<@NotBlank @Size(max = 50) String> tags) {}
