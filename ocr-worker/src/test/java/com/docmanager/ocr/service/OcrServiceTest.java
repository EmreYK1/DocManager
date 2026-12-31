package com.docmanager.ocr.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OcrServiceTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @TempDir
    private Path dir;

    @Mock
    private ProcessRunner runner;

    private OcrService service;

    @BeforeEach
    void setUp() {
        service = new OcrService(runner, "deu+eng", TIMEOUT, "gs", "tesseract");
    }

    /** Simuliert Ghostscript: legt zwei Seitenbilder an. */
    private void renderPages() throws Exception {
        when(runner.run(
                        eq(dir),
                        eq(TIMEOUT),
                        argThat(cmd -> cmd != null && cmd.getFirst().equals("gs"))))
                .thenAnswer(inv -> {
                    assertThat(inv.<List<String>>getArgument(2))
                            .contains("-sOutputFile=" + dir.resolve("page-%03d.png"))
                            .endsWith(dir.resolve("input.pdf").toString());
                    Files.writeString(dir.resolve("page-002.png"), "x");
                    Files.writeString(dir.resolve("page-001.png"), "x");
                    return "";
                });
    }

    @Test
    void joinsTextOfAllPagesInOrder() throws Exception {
        renderPages();
        when(runner.run(dir, TIMEOUT, tesseract("page-001.png"))).thenReturn("Seite eins\n");
        when(runner.run(dir, TIMEOUT, tesseract("page-002.png"))).thenReturn("Page two\n");

        assertThat(service.extractText(dir.resolve("input.pdf"))).isEqualTo("Seite eins\nPage two");
    }

    @Test
    void tesseractError_isThrown() throws Exception {
        renderPages();
        when(runner.run(dir, TIMEOUT, tesseract("page-001.png"))).thenThrow(new OcrException("Exit-Code 1"));

        assertThatThrownBy(() -> service.extractText(dir.resolve("input.pdf"))).hasMessage("Exit-Code 1");
    }

    @Test
    void noPages_isAnError() throws Exception {
        when(runner.run(any(), any(), any())).thenReturn("");

        assertThatThrownBy(() -> service.extractText(dir.resolve("input.pdf")))
                .isInstanceOf(OcrException.class)
                .hasMessageContaining("keine Seiten");
    }

    /** Echter Test mit installiertem Tesseract und Ghostscript; sonst übersprungen. */
    @Test
    @EnabledIf("toolsInstalled")
    void recognizesHelloInHelloWorldPdf() throws Exception {
        Path pdf = dir.resolve("input.pdf");
        try (var in = getClass().getResourceAsStream("/HelloWorld.pdf")) {
            Files.copy(in, pdf);
        }
        String gs = available("gs") ? "gs" : "gswin64c";
        var real = new OcrService(new ProcessRunner(), "eng", Duration.ofSeconds(120), gs, "tesseract");

        assertThat(real.extractText(pdf)).containsIgnoringCase("Hello");
    }

    static boolean toolsInstalled() {
        return available("tesseract") && (available("gs") || available("gswin64c"));
    }

    private static boolean available(String command) {
        try {
            Process p = new ProcessBuilder(command, "--version")
                    .redirectErrorStream(true)
                    .start();
            p.getInputStream().readAllBytes();
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private List<String> tesseract(String page) {
        return List.of("tesseract", dir.resolve(page).toString(), "stdout", "-l", "deu+eng");
    }
}
