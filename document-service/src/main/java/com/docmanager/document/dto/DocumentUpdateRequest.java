package com.docmanager.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

/** PATCH-Semantik: alle Felder optional. Den Status setzt nur die Texterkennung. */
public record DocumentUpdateRequest(
        // Nicht @NotBlank: Fehlt das Feld (null), bleibt der Name unverändert
        @Pattern(regexp = "(?s).*\\S.*", message = "Dateiname darf nicht leer sein") @Size(max = 255)
        String filename,

        UUID folderId,
        boolean clearFolder,

        // Ersetzt alle Tags, eine leere Liste entfernt sie
        @Size(max = 20, message = "Höchstens 20 Tags sind erlaubt")
        Set<
                        @NotBlank(message = "Ein Tag darf nicht leer sein")
                        @Size(max = 50, message = "Ein Tag darf maximal 50 Zeichen lang sein") String>
                tags) {}
