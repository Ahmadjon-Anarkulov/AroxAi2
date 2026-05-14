package com.aroxai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "aroxai")
public class AppConfig {
    private AnthropicConfig anthropic = new AnthropicConfig();
    private ChatConfig chat = new ChatConfig();
    private List<Map<String, String>> models;

    @Data
    public static class AnthropicConfig {
        private String apiKey;
        private String baseUrl = "https://api.anthropic.com/v1";
        private String apiVersion = "2023-06-01";
    }

    @Data
    public static class ChatConfig {
        private String defaultModel = "claude-3-5-sonnet-20241022";
        private Integer defaultMaxTokens = 8192;
        private Double defaultTemperature = 0.7;
        private Integer titleMaxTokens = 48;
    }

    public String getApiKey() {
        if (anthropic.apiKey != null && !anthropic.apiKey.isEmpty()) {
            return anthropic.apiKey;
        }
        return System.getenv("ANTHROPIC_API_KEY");
    }

    public String getBaseUrl() {
        return anthropic.baseUrl;
    }

    public String getApiVersion() {
        return anthropic.apiVersion;
    }

    public String getDefaultModel() {
        return chat.defaultModel;
    }

    public Integer getDefaultMaxTokens() {
        return chat.defaultMaxTokens;
    }

    public Double getDefaultTemperature() {
        return chat.defaultTemperature;
    }

    public Integer getTitleMaxTokens() {
        return chat.titleMaxTokens;
    }

    public List<com.aroxai.model.Model> getModels() {
        return models.stream()
            .map(m -> new com.aroxai.model.Model(m.get("id"), m.get("label")))
            .toList();
    }
}
