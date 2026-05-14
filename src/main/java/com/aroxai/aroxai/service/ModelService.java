package com.aroxai.aroxai.service;

import com.aroxai.aroxai.config.AroxAiProperties;
import com.aroxai.aroxai.dto.ModelInfoDto;
import com.aroxai.aroxai.exception.InvalidModelException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ModelService {

  private final AroxAiProperties properties;

  public ModelService(AroxAiProperties properties) {
    this.properties = properties;
  }

  public List<ModelInfoDto> listModels() {
    return properties.getModels().stream()
        .map(m -> new ModelInfoDto(m.getId(), m.getLabel() != null ? m.getLabel() : m.getId()))
        .toList();
  }

  public String resolveModelId(String requested) {
    String def = properties.getChat().getDefaultModel();
    String model = requested == null || requested.isBlank() ? def : requested.trim();
    List<String> allowed =
        properties.getModels().stream().map(AroxAiProperties.ModelOption::getId).toList();
    if (allowed.isEmpty()) {
      return model;
    }
    if (!allowed.contains(model)) {
      throw new InvalidModelException(model);
    }
    return model;
  }
}
