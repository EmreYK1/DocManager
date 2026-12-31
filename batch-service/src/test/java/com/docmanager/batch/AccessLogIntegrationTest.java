package com.docmanager.batch;

import com.docmanager.batch.entity.AccessStatistic;
import com.docmanager.batch.repository.AccessStatisticRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Ein ganzer Batch-Lauf mit echter PostgreSQL, von der XML-Datei bis in die Tabelle. Braucht Docker. */
@Testcontainers
@SpringBootTest(properties = "app.batch.cron=-") // kein Lauf nach Zeitplan, der Test startet ihn selbst
class AccessLogIntegrationTest {

    private static final Path SAMPLES = Path.of("../docs/samples");

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void directories(DynamicPropertyRegistry registry) {
        registry.add("app.batch.input-dir", () -> dir.resolve("input"));
        registry.add("app.batch.archive-dir", () -> dir.resolve("archive"));
        registry.add("app.batch.error-dir", () -> dir.resolve("error"));
    }

    @Autowired
    private AccessLogJob job;

    @Autowired
    private AccessStatisticRepository repository;

    @BeforeEach
    void setUp() throws IOException {
        repository.deleteAll();
        Files.createDirectories(dir.resolve("input"));
    }

    @Test
    void importsSampleFile_andCountsRepeatedFileOnlyOnce() throws IOException {
        runWith("access-log.xml", "erste.xml");
        runWith("access-log.xml", "zweite.xml");

        assertThat(repository.findAll())
                .extracting(AccessStatistic::getAccessCount)
                .containsExactlyInAnyOrder(12, 3, 27);
        assertThat(repository.findAll())
                .extracting(statistic -> statistic.getId().source())
                .containsOnly("intranet");
        assertThat(dir.resolve("input")).isEmptyDirectory();
    }

    @Test
    void correctedFileOverwritesOldCount() throws IOException {
        runWith("access-log.xml", "log.xml");
        String corrected = Files.readString(SAMPLES.resolve("access-log.xml")).replace("\"27\"", "\"30\"");
        Files.writeString(dir.resolve("input/korrektur.xml"), corrected);
        job.run();

        assertThat(repository.findAll())
                .extracting(AccessStatistic::getAccessCount)
                .containsExactlyInAnyOrder(12, 3, 30);
    }

    @Test
    void invalidFileChangesNothingInDatabase() throws IOException {
        runWith("access-log-invalid.xml", "log.xml");

        assertThat(repository.count()).isZero();
        assertThat(dir.resolve("error")).isNotEmptyDirectory();
    }

    private void runWith(String sample, String name) throws IOException {
        Files.copy(SAMPLES.resolve(sample), dir.resolve("input").resolve(name));
        job.run();
    }
}
