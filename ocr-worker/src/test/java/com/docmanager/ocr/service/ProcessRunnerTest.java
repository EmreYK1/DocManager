package com.docmanager.ocr.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessRunnerTest {

    private static final String JAVA = System.getProperty("java.home") + "/bin/java";
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @TempDir
    private Path dir;

    private final ProcessRunner runner = new ProcessRunner();

    @Test
    void returnsStandardOutput() throws Exception {
        assertThat(runner.run(dir, TIMEOUT, List.of(JAVA, "--version"))).containsIgnoringCase("runtime");
    }

    @Test
    void failsWithErrorOutputOnNonZeroExitCode() {
        assertThatThrownBy(() -> runner.run(dir, TIMEOUT, List.of(JAVA, "--gibt-es-nicht")))
                .isInstanceOf(OcrException.class)
                .hasMessageContaining("Exit-Code 1")
                .hasMessageContaining("--gibt-es-nicht");
    }

    @Test
    void failsWhenCommandDoesNotExist() {
        assertThatThrownBy(() -> runner.run(dir, TIMEOUT, List.of("gibt-es-nicht-xyz")))
                .isInstanceOf(IOException.class);
    }

    @Test
    void abortsOnTimeout() {
        // Der JVM-Start dauert länger als 0 ms, der Prozess wird also wegen Timeout abgebrochen
        assertThatThrownBy(() -> runner.run(dir, Duration.ZERO, List.of(JAVA, "--version")))
                .isInstanceOf(OcrException.class)
                .hasMessageContaining("Timeout");
    }
}
