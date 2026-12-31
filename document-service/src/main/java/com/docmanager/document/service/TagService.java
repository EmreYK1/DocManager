package com.docmanager.document.service;

import com.docmanager.document.entity.Tag;
import com.docmanager.document.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class TagService {

    private final TagRepository tagRepository;

    /** Liefert die Tags zu den Namen und legt fehlende an. Groß- und Kleinschreibung spielt keine Rolle. */
    public Set<Tag> findOrCreate(Collection<String> names) {
        Set<String> distinctNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.forEach(name -> distinctNames.add(name.trim()));
        return distinctNames.stream()
                .map(name ->
                        tagRepository.findByNameIgnoreCase(name).orElseGet(() -> tagRepository.save(new Tag(name))))
                .collect(Collectors.toSet());
    }
}
