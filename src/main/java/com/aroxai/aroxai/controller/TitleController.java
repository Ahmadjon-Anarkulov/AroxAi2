package com.aroxai.aroxai.controller;

import com.aroxai.aroxai.dto.TitleRequest;
import com.aroxai.aroxai.service.TitleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class TitleController {

  private final TitleService titleService;

  public TitleController(TitleService titleService) {
    this.titleService = titleService;
  }

  @PostMapping("/title")
  public Map<String, String> title(@Valid @RequestBody TitleRequest request) throws Exception {
    return Map.of("title", titleService.generateTitle(request));
  }
}
