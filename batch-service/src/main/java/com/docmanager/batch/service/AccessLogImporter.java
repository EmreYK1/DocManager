package com.docmanager.batch.service;

import com.docmanager.batch.entity.AccessStatistic;
import com.docmanager.batch.entity.AccessStatisticId;
import com.docmanager.batch.repository.AccessStatisticRepository;
import com.docmanager.batch.xml.AccessLog;
import com.docmanager.batch.xml.AccessLogReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Übernimmt eine Zugriffslog-Datei in die Datenbank, ganz oder gar nicht. */
@Service
@RequiredArgsConstructor
public class AccessLogImporter {

    private final AccessLogReader reader;
    private final AccessStatisticRepository repository;

    /** @return Anzahl der gespeicherten Einträge */
    @Transactional
    public int importFile(Path file) throws IOException {
        AccessLog accessLog = reader.read(file);
        List<AccessStatistic> statistics = accessLog.getAccesses().stream()
                .map(access -> new AccessStatistic(
                        new AccessStatisticId(accessLog.getSource(), accessLog.getDate(), access.getDocumentId()),
                        access.getCount()))
                .toList();
        return repository.saveAll(statistics).size();
    }
}
