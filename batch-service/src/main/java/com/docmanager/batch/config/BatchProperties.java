package com.docmanager.batch.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

/** @param filePattern Muster für Dateinamen, z. B. {@code *.xml} */
@Validated
@ConfigurationProperties("app.batch")
public record BatchProperties(
        @NotNull Path inputDir,
        @NotNull Path archiveDir,
        @NotNull Path errorDir,
        @NotBlank String filePattern) {}
