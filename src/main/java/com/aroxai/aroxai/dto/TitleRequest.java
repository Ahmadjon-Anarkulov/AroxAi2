package com.aroxai.aroxai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TitleRequest {

  @NotBlank
  @Size(max = 8000)
  private String text;

  private String model;

  public String getText() {
    return text;
  }

  public void setText(String text) {
    this.text = text;
  }

  public String getModel() {
    return model;
  }

  public void setModel(String model) {
    this.model = model;
  }
}
