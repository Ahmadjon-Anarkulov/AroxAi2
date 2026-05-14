package com.aroxai.aroxai.controller;

import com.aroxai.aroxai.dto.ModelInfoDto;
import com.aroxai.aroxai.service.ModelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/models")
public class ModelsController {

  private final ModelService modelService;

  public ModelsController(ModelService modelService) {
    this.modelService = modelService;
  }

  @GetMapping
  public List<ModelInfoDto> list() {
    return modelService.listModels();
  }
}
