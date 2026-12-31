package com.docmanager.batch.xml;

import com.docmanager.batch.exception.InvalidAccessLogException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.oxm.Unmarshaller;
import org.springframework.oxm.XmlMappingException;
import org.springframework.stereotype.Component;

import javax.xml.transform.stream.StreamSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Liest eine XML-Datei ein. Geprüft wird sie dabei gegen das XSD, siehe XmlConfig. */
@Component
@RequiredArgsConstructor
public class AccessLogReader {

    private final Unmarshaller unmarshaller;

    /**
     * @throws InvalidAccessLogException wenn der Inhalt nicht zum XSD passt
     * @throws IOException wenn sich die Datei nicht lesen lässt
     */
    public AccessLog read(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return (AccessLog) unmarshaller.unmarshal(new StreamSource(in));
        } catch (XmlMappingException e) {
            // Der eigentliche Grund mit Feldname steckt ganz innen
            String reason = NestedExceptionUtils.getMostSpecificCause(e).getMessage();
            throw new InvalidAccessLogException("Ungültiges Zugriffslog " + file.getFileName() + ": " + reason, e);
        }
    }
}
