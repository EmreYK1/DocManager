package com.docmanager.batch;

import com.docmanager.batch.config.BatchProperties;
import com.docmanager.batch.exception.InvalidAccessLogException;
import com.docmanager.batch.service.AccessLogImporter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Verarbeitet nach Zeitplan alle Dateien im Eingangsordner und räumt sie danach weg. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccessLogJob {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss_");

    private final AccessLogImporter importer;
    private final BatchProperties properties;

    @Scheduled(cron = "${app.batch.cron}", zone = "${app.batch.zone}")
    public void run() throws IOException {
        List<Path> files = findFiles();
        log.info("Batch-Lauf gestartet: {} Dateien in {}", files.size(), properties.inputDir());
        long imported = files.stream().filter(this::process).count();
        log.info("Batch-Lauf beendet: {} von {} Dateien importiert", imported, files.size());
    }

    private List<Path> findFiles() throws IOException {
        Files.createDirectories(properties.inputDir());
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> matches =
                Files.newDirectoryStream(properties.inputDir(), properties.filePattern())) {
            matches.forEach(files::add);
        }
        return files.stream().filter(Files::isRegularFile).sorted().toList();
    }

    /** Ein Fehler betrifft nur diese eine Datei. Bei technischen Fehlern bleibt sie für den nächsten Lauf liegen. */
    private boolean process(Path file) {
        try {
            boolean imported = importIfValid(file);
            move(file, imported ? properties.archiveDir() : properties.errorDir());
            return imported;
        } catch (IOException | RuntimeException e) {
            log.error("{} bleibt liegen, neuer Versuch beim nächsten Lauf", file.getFileName(), e);
            return false;
        }
    }

    private boolean importIfValid(Path file) throws IOException {
        try {
            log.info("{} importiert: {} Einträge", file.getFileName(), importer.importFile(file));
            return true;
        } catch (InvalidAccessLogException e) {
            log.warn("{}, Grund: {}", e.getMessage(), e.getCause().getMessage());
            return false;
        }
    }

    /** Der Zeitstempel verhindert, dass eine frühere Datei mit gleichem Namen überschrieben wird. */
    private static void move(Path file, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Files.move(file, targetDir.resolve(LocalDateTime.now().format(TIMESTAMP) + file.getFileName()));
    }
}
