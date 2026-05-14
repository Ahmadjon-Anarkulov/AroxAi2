package com.aroxai.aroxai.controller;

import com.aroxai.aroxai.config.AroxAiProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class StatusController {

  private final AroxAiProperties properties;

  public StatusController(AroxAiProperties properties) {
    this.properties = properties;
  }

  @GetMapping("/status")
  public Map<String, Boolean> status() {
    String k = properties.getAnthropic().getApiKey();
    boolean set = k != null && !k.isBlank();
    return Map.of("apiKeySet", set);
  }
}
