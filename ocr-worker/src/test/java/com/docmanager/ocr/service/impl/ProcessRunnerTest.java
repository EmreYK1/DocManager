package com.docmanager.ocr.service.impl;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessRunnerTest {

    private static final String JAVA = System.getProperty("java.home") + "/bin/java";

    private final ProcessRunner runner = new ProcessRunner();

    @Test
    void capturesOutputAndExitCode() throws Exception {
        ProcessRunner.Result result = runner.run(List.of(JAVA, "-version"), Duration.ofSeconds(30));

        assertThat(result.exitCode()).isZero();
        assertThat(result.timedOut()).isFalse();
        assertThat(result.stderr()).contains("version");
    }

    @Test
    void reportsNonZeroExitCode() throws Exception {
        ProcessRunner.Result result = runner.run(List.of(JAVA, "--gibt-es-nicht"), Duration.ofSeconds(30));

        assertThat(result.exitCode()).isNotZero();
        assertThat(result.timedOut()).isFalse();
    }

    @Test
    void failsWhenCommandDoesNotExist() {
        assertThatThrownBy(() -> runner.run(List.of("gibt-es-nicht-xyz"), Duration.ofSeconds(5)))
                .isInstanceOf(IOException.class);
    }

    @Test
    void abortsOnTimeout() throws Exception {
        // Der JVM-Start dauert länger als 0 ms, der Prozess wird also wegen Timeout abgebrochen
        ProcessRunner.Result result = runner.run(List.of(JAVA, "-version"), Duration.ZERO);

        assertThat(result.timedOut()).isTrue();
        assertThat(result.exitCode()).isEqualTo(-1);
    }
}
