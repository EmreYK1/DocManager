package com.docmanager.genai.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiConfigTest {

    @Test
    void createsRestClientWithBaseUrlAndTimeout() {
        RestClient client = new GeminiConfig().geminiRestClient("http://gemini.test", Duration.ofSeconds(5));

        assertThat(client).isNotNull();
    }
}

