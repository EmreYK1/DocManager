package com.docmanager.ocr.service;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Startet externe Programme. Eigene Klasse, damit Tests sie mocken können. */
@Component
public class ProcessRunner {

    /**
     * @param workDir Verzeichnis für die Ausgaben des Programms
     * @return Standardausgabe
     * @throws OcrException bei Timeout oder Exit-Code ungleich 0
     */
    public String run(Path workDir, Duration timeout, List<String> command) throws IOException {
        Path out = workDir.resolve("stdout.txt");
        Path err = workDir.resolve("stderr.txt");
        Process process = new ProcessBuilder(command)
                .redirectOutput(out.toFile())
                .redirectError(err.toFile())
                .start();
        try {
            process.getOutputStream().close();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly().waitFor();
                throw new OcrException(
                        command.getFirst() + " hat das Timeout von " + timeout.toSeconds() + " s überschritten");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OcrException("OCR wurde unterbrochen");
        } finally {
            process.destroyForcibly();
        }
        if (process.exitValue() != 0) {
            throw new OcrException(command.getFirst() + " fehlgeschlagen (Exit-Code " + process.exitValue() + "): "
                    + read(err).trim());
        }
        return read(out);
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }
}
