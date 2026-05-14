package com.aroxai.aroxai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ChatStreamRequest {

  @NotEmpty
  @Valid
  private List<ChatMessageDto> messages;

  /** Optional override; falls back to server default */
  private String model;

  private Double temperature;

  private Integer maxTokens;

  /** Optional system prompt */
  @Size(max = 20000)
  private String system;

  public List<ChatMessageDto> getMessages() {
    return messages;
  }

  public void setMessages(List<ChatMessageDto> messages) {
    this.messages = messages;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public Double getTemperature() {
    return temperature;
  }

  public void setTemperature(Double temperature) {
    this.temperature = temperature;
  }

  public Integer getMaxTokens() {
    return maxTokens;
  }

  public void setMaxTokens(Integer maxTokens) {
    this.maxTokens = maxTokens;
  }

  public String getSystem() {
    return system;
  }

  public void setSystem(String system) {
    this.system = system;
  }
}
