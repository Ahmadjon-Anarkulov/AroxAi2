package com.aroxai.aroxai.controller;

import com.aroxai.aroxai.dto.ChatStreamRequest;
import com.aroxai.aroxai.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequestMapping("/api/chat")
public class ChatController {

  private static final Logger log = LoggerFactory.getLogger(ChatController.class);

  private final ChatService chatService;

  public ChatController(ChatService chatService) {
    this.chatService = chatService;
  }

  @PostMapping(
      value = "/stream",
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(
      @Valid @RequestBody ChatStreamRequest request, HttpServletRequest httpRequest) {
    log.debug(
        "POST /api/chat/stream: messageCount={}, modelParam={}, maxTokens={}, temp={}",
        request.getMessages() != null ? request.getMessages().size() : 0,
        request.getModel(),
        request.getMaxTokens(),
        request.getTemperature());
    String clientKey = clientKey(httpRequest);
    return chatService.stream(request, clientKey);
  }

  private static String clientKey(HttpServletRequest req) {
    String forwarded = req.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      return forwarded.split(",")[0].trim();
    }
    return req.getRemoteAddr() != null ? req.getRemoteAddr() : "anonymous";
  }
}
