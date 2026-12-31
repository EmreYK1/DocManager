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
    @DisplayName("findOrCreate() nutzt vorhandene Tags und legt nur fehlende an")
    void findOrCreate_reusesExistingTags() {
        Tag existing = new Tag("Rechnung");
        when(repository.findByNameIgnoreCase("rechnung")).thenReturn(Optional.of(existing));
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.findOrCreate(List.of("rechnung", "Neu")))
                .contains(existing)
                .extracting(Tag::getName)
                .containsExactlyInAnyOrder("Rechnung", "Neu");
    }

    @Test
    @DisplayName("findOrCreate() fasst Namen zusammen, die sich nur in Schreibweise und Leerzeichen unterscheiden")
    void findOrCreate_ignoresCaseAndSpaces() {
        when(repository.save(any())).then(returnsFirstArg());

        assertThat(service.findOrCreate(List.of(" Steuer ", "steuer", "STEUER")))
                .extracting(Tag::getName)
                .containsExactly("Steuer");
        verify(repository, times(1)).save(any());
    }
}
