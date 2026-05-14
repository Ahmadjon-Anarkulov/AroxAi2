package com.aroxai.aroxai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "aroxai")
public class AroxAiProperties {

  private final Anthropic anthropic = new Anthropic();
  private final Chat chat = new Chat();
  private final RateLimit rateLimit = new RateLimit();
  private List<ModelOption> models = new ArrayList<>();

  public Anthropic getAnthropic() {
    return anthropic;
  }

  public Chat getChat() {
    return chat;
  }

  public RateLimit getRateLimit() {
    return rateLimit;
  }

  public List<ModelOption> getModels() {
    return models;
  }

  public void setModels(List<ModelOption> models) {
    this.models = models != null ? models : new ArrayList<>();
  }

  public static class Anthropic {
    private String apiKey = "";
    private String baseUrl = "https://api.anthropic.com";
    /** Messages API version header */
    private String apiVersion = "2023-06-01";

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey == null ? "" : apiKey;
    }

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }

    public String getApiVersion() {
      return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
      this.apiVersion = apiVersion;
    }
  }

  public static class Chat {
    private String defaultModel = "claude-sonnet-4-6";
    private int defaultMaxTokens = 8192;
    private double defaultTemperature = 0.7;
    private int titleMaxTokens = 48;

    public String getDefaultModel() {
      return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
      this.defaultModel = defaultModel;
    }

    public int getDefaultMaxTokens() {
      return defaultMaxTokens;
    }

    public void setDefaultMaxTokens(int defaultMaxTokens) {
      this.defaultMaxTokens = defaultMaxTokens;
    }

    public double getDefaultTemperature() {
      return defaultTemperature;
    }

    public void setDefaultTemperature(double defaultTemperature) {
      this.defaultTemperature = defaultTemperature;
    }

    public int getTitleMaxTokens() {
      return titleMaxTokens;
    }

    public void setTitleMaxTokens(int titleMaxTokens) {
      this.titleMaxTokens = titleMaxTokens;
    }
  }

  public static class RateLimit {
    /** Max streaming chat requests per client key per minute */
    private int requestsPerMinute = 40;

    public int getRequestsPerMinute() {
      return requestsPerMinute;
    }

    public void setRequestsPerMinute(int requestsPerMinute) {
      this.requestsPerMinute = requestsPerMinute;
    }
  }

  public static class ModelOption {
    private String id;
    private String label;

    public String getId() {
      return id;
    }

    public void setId(String id) {
      this.id = id;
    }

    public String getLabel() {
      return label;
    }

    public void setLabel(String label) {
      this.label = label;
    }
  }
}
