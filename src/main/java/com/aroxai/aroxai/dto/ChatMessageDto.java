package com.aroxai.aroxai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ChatMessageDto {

  @NotBlank
  @Pattern(regexp = "(?i)^(user|assistant)$")
  private String role;

  @NotBlank
  private String content;

  public String getRole() {
    return role;
  }

  public void setRole(String role) {
    this.role = role;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }
}
