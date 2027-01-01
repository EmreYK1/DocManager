package com.docmanager.document.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentTest {

    private final Document document = new Document("test.pdf", "application/pdf", 1L, null, "key");

    @Test
    void failSummary_keepsTextAndSearchability() {
        document.finishOcr(true, "Hello");

        assertThat(document.finishSummary(false, null)).isTrue();

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.SUMMARY_FAILED);
        assertThat(document.getOcrText()).isEqualTo("Hello");
        assertThat(document.isSearchable()).isTrue();
    }

    @Test
    void failSummary_onlyWorksAfterOcr() {
        assertThat(document.finishSummary(false, null)).isFalse();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.OCR_PENDING);

        document.finishOcr(true, "Hello");
        document.finishSummary(false, null);

        assertThat(document.finishSummary(false, null)).isFalse();
        assertThat(document.finishOcr(true, "verspätet")).isFalse();
        assertThat(document.finishOcr(false, null)).isFalse();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.SUMMARY_FAILED);
    }
}
