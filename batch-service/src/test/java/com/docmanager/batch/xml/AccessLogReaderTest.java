package com.docmanager.batch.xml;

import com.docmanager.batch.config.XmlConfig;
import com.docmanager.batch.exception.InvalidAccessLogException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Die Beispieldateien aus docs/samples müssen immer zum XSD passen. */
@SpringJUnitConfig({XmlConfig.class, AccessLogReader.class})
class AccessLogReaderTest {

    private static final Path SAMPLES = Path.of("../docs/samples");
    private static final String VALID_ACCESS =
            "<access documentId=\"3f2b8c1e-5d47-4a90-9c36-0b7e21f4a8d5\" count=\"1\"/>";

    @TempDir
    private Path dir;

    @Autowired
    private AccessLogReader reader;

    @Test
    void readsSampleFile() throws IOException {
        AccessLog accessLog = reader.read(SAMPLES.resolve("access-log.xml"));

        assertThat(accessLog.getSource()).isEqualTo("intranet");
        assertThat(accessLog.getDate()).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(accessLog.getAccesses())
                .extracting(AccessLog.Access::getCount)
                .containsExactly(12, 3, 27);
        assertThat(accessLog.getAccesses().getFirst().getDocumentId())
                .isEqualTo(UUID.fromString("3f2b8c1e-5d47-4a90-9c36-0b7e21f4a8d5"));
    }

    @Test
    void rejectsInvalidSampleFile() {
        assertThatThrownBy(() -> reader.read(SAMPLES.resolve("access-log-invalid.xml")))
                .isInstanceOf(InvalidAccessLogException.class)
                .hasMessageContaining("access-log-invalid.xml")
                .hasMessageContaining("minInclusive");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "kein XML",
                "<accessLog date=\"2026-12-30\"/>",
                "<accessLog source=\"\" date=\"2026-12-30\"/>",
                "<accessLog source=\"a\" date=\"30.12.2026\"/>",
                "<accessLog source=\"a\" date=\"2026-12-30Z\"/>",
                "<accessLog source=\"a\" date=\"2026-12-30\"><access documentId=\"1\" count=\"1\"/></accessLog>",
                "<accessLog source=\"a\" date=\"2026-12-30\">" + VALID_ACCESS + VALID_ACCESS + "</accessLog>"
            })
    void rejectsContentThatDoesNotMatchTheSchema(String xml) throws IOException {
        Path file = Files.writeString(dir.resolve("log.xml"), xml);

        assertThatThrownBy(() -> reader.read(file)).isInstanceOf(InvalidAccessLogException.class);
    }

    /** Über externe Entities könnte ein Angreifer sonst Dateien vom Server auslesen (XXE). */
    @Test
    void rejectsExternalEntity() throws IOException {
        Path secret = Files.writeString(dir.resolve("secret.txt"), "geheim");
        Path file = Files.writeString(
                dir.resolve("log.xml"),
                "<!DOCTYPE accessLog [<!ENTITY x SYSTEM \"" + secret.toUri() + "\">]>"
                        + "<accessLog source=\"a\" date=\"2026-12-30\">&x;</accessLog>");

        assertThatThrownBy(() -> reader.read(file))
                .isInstanceOf(InvalidAccessLogException.class)
                .hasStackTraceContaining("DOCTYPE");
    }

    @Test
    void reportsUnreadableFileAsTechnicalError() {
        assertThatThrownBy(() -> reader.read(dir.resolve("fehlt.xml"))).isInstanceOf(NoSuchFileException.class);
    }
}
