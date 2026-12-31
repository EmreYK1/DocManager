package com.docmanager.batch;

import com.docmanager.batch.config.BatchProperties;
import com.docmanager.batch.exception.InvalidAccessLogException;
import com.docmanager.batch.service.AccessLogImporter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessLogJobTest {

    @TempDir
    private Path dir;

    @Mock
    private AccessLogImporter importer;

    private AccessLogJob job;

    @BeforeEach
    void setUp() {
        job = new AccessLogJob(importer, new BatchProperties(dir("input"), dir("archive"), dir("error"), "*.xml"));
    }

    @Test
    void archivesImportedFile() throws IOException {
        incoming("a.xml");

        job.run();

        assertThat(filesIn("input")).isEmpty();
        assertThat(filesIn("archive")).singleElement().asString().matches("\\d{8}-\\d{6}_a\\.xml");
    }

    @Test
    void invalidFileGoesToErrorDirAndDoesNotStopTheOthers() throws IOException {
        Path invalid = incoming("a.xml");
        incoming("b.xml");
        when(importer.importFile(any())).thenReturn(1);
        when(importer.importFile(invalid))
                .thenThrow(new InvalidAccessLogException("Ungültig", new IllegalArgumentException("Grund")));

        job.run();

        assertThat(filesIn("input")).isEmpty();
        assertThat(filesIn("error")).singleElement().asString().endsWith("_a.xml");
        assertThat(filesIn("archive")).singleElement().asString().endsWith("_b.xml");
    }

    @Test
    void keepsFileForNextRunWhenDatabaseIsDown() throws IOException {
        Path file = incoming("a.xml");
        when(importer.importFile(file)).thenThrow(new DataAccessResourceFailureException("Datenbank weg"));

        job.run();

        assertThat(filesIn("input")).containsExactly("a.xml");
        assertThat(filesIn("archive")).isEmpty();
        assertThat(filesIn("error")).isEmpty();
    }

    @Test
    void ignoresOtherFileNamesAndDirectories() throws IOException {
        incoming("a.xml.tmp");
        Files.createDirectory(dir("input").resolve("ordner.xml"));

        job.run();

        verify(importer, never()).importFile(any());
        assertThat(filesIn("input")).containsExactly("a.xml.tmp", "ordner.xml");
    }

    @Test
    void createsMissingInputDir() throws IOException {
        job.run();

        assertThat(dir("input")).isDirectory();
    }

    private Path dir(String name) {
        return dir.resolve(name);
    }

    private Path incoming(String name) throws IOException {
        Files.createDirectories(dir("input"));
        return Files.createFile(dir("input").resolve(name));
    }

    private List<String> filesIn(String name) throws IOException {
        if (Files.notExists(dir(name))) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir(name))) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }
}
