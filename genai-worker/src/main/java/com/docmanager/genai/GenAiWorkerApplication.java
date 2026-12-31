package com.docmanager.genai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

@EnableRetry
@SpringBootApplication
public class GenAiWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(GenAiWorkerApplication.class, args);
    }
}
