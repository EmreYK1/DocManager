package com.docmanager.ocr.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** OCR: Ghostscript wandelt das PDF in PNG-Seiten, Tesseract erkennt den Text je Seite. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcrService {

    private final ProcessRunner processRunner;

    @Value("${app.ocr.language}")
    private final String language;

    /** Gilt für jeden einzelnen Aufruf von Ghostscript oder Tesseract. */
    @Value("${app.ocr.timeout-seconds}s")
    private final Duration timeout;

    @Value("${app.ocr.ghostscript-command}")
    private final String ghostscript;

    @Value("${app.ocr.tesseract-command}")
    private final String tesseract;

    /** Die Seitenbilder landen neben dem PDF. Das Verzeichnis räumt der Aufrufer auf. */
    public String extractText(Path pdf) throws IOException {
        Path dir = pdf.toAbsolutePath().getParent();
        processRunner.run(
                dir,
                timeout,
                List.of(
                        ghostscript,
                        "-dNOPAUSE",
                        "-dBATCH",
                        "-dSAFER",
                        "-sDEVICE=png16m",
                        "-r300",
                        "-sOutputFile=" + dir.resolve("page-%03d.png"),
                        pdf.toAbsolutePath().toString()));
        List<Path> pages;
        try (Stream<Path> files = Files.list(dir)) {
            pages = files.filter(p -> p.toString().endsWith(".png")).sorted().toList();
        }
        if (pages.isEmpty()) {
            throw new OcrException("Ghostscript hat keine Seiten erzeugt");
        }
        List<String> texts = new ArrayList<>();
        for (Path page : pages) {
            texts.add(processRunner
                    .run(dir, timeout, List.of(tesseract, page.toString(), "stdout", "-l", language))
                    .trim());
        }
        String text = String.join("\n", texts).trim();
        log.info("OCR abgeschlossen: {} Seite(n), {} Zeichen", pages.size(), text.length());
        return text;
    }
}
