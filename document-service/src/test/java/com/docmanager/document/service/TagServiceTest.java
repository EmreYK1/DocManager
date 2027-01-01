package com.docmanager.document.service;

import com.docmanager.document.entity.Tag;
import com.docmanager.document.repository.TagRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TagServiceTest {

    private final TagRepository repository = mock(TagRepository.class);
    private final TagService service = new TagService(repository);

    @Test
    @DisplayName("Vorhandene Tags werden wiederverwendet, nur fehlende angelegt, Schreibweise egal")
    void findOrCreate_reusesExistingTags() {
        Tag existing = new Tag("rechnung");
        when(repository.findByName("rechnung")).thenReturn(Optional.of(existing));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.findOrCreate(List.of("Rechnung", " Steuer ", "STEUER")))
                .contains(existing)
                .extracting(Tag::getName)
                .containsExactlyInAnyOrder("rechnung", "steuer");
        verify(repository, times(1)).save(any());
    }
}
