package com.gtech.automaticbroker.websearch;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.gtech.automaticbroker.websearch.config.DocumentProperties;

@SpringBootApplication
@EnableConfigurationProperties({SearchProperties.class, DocumentProperties.class})
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
