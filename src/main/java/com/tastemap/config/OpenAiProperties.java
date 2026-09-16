package com.tastemap.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "openai")
public class OpenAiProperties {
    private boolean enabled;
    private String apiKey;
    private String baseUrl = "https://api.openai.com/v1";
    private String model = "gpt-5.4-mini";
    private int timeoutSeconds = 30;

    public boolean isConfigured() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }
}
