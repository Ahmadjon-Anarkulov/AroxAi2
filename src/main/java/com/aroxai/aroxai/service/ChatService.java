package com.aroxai.aroxai.service;

import com.aroxai.aroxai.config.AroxAiProperties;
import com.aroxai.aroxai.dto.ChatStreamRequest;
import com.aroxai.aroxai.exception.ApiKeyMissingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ChatService {

  private static final Logger log = LoggerFactory.getLogger(ChatService.class);

  private final AroxAiProperties properties;
  private final AnthropicClient anthropicClient;
  private final RateLimiterService rateLimiterService;
  private final ModelService modelService;
  private final Executor virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();

  public ChatService(
      AroxAiProperties properties,
      AnthropicClient anthropicClient,
      RateLimiterService rateLimiterService,
      ModelService modelService) {
    this.properties = properties;
    this.anthropicClient = anthropicClient;
    this.rateLimiterService = rateLimiterService;
    this.modelService = modelService;
  }

  public SseEmitter stream(ChatStreamRequest request, String clientKey) {
    requireApiKey();
    rateLimiterService.acquire(clientKey, properties.getRateLimit().getRequestsPerMinute());
    String model = modelService.resolveModelId(request.getModel());

    log.info(
        "SSE /api/chat/stream: clientKey={}, model={}, incomingMessages={}",
        maskClient(clientKey),
        model,
        request.getMessages() != null ? request.getMessages().size() : 0);

    SseEmitter emitter = new SseEmitter(30L * 60 * 1000);
    emitter.onCompletion(() -> log.debug("SSE emitter completed"));
    emitter.onTimeout(() -> log.warn("SSE emitter timeout"));
    emitter.onError(ex -> log.warn("SSE emitter error callback: {}", ex.toString()));

    AtomicInteger deltaFrames = new AtomicInteger(0);
    AtomicInteger charsForwarded = new AtomicInteger(0);

    virtualExecutor.execute(
        () -> {
          try {
            anthropicClient.streamMessages(
                request,
                model,
                token -> {
                  try {
                    Map<String, String> payload = Map.of("text", token);
                    emitter.send(
                        SseEmitter.event().name("delta").data(payload, MediaType.APPLICATION_JSON));
                    deltaFrames.incrementAndGet();
                    charsForwarded.addAndGet(token.length());
                  } catch (IOException ex) {
                    log.debug("SSE send failed (client disconnect?): {}", ex.toString());
                    throw new RuntimeException(ex);
                  }
                });
            emitter.send(
                SseEmitter.event().name("done").data(Map.of("ok", true), MediaType.APPLICATION_JSON));
            log.info(
                "SSE stream success: deltaFrames={}, approxChars={}",
                deltaFrames.get(),
                charsForwarded.get());
            emitter.complete();
          } catch (Exception ex) {
            log.error("SSE stream failure: {}", ex.toString(), ex);
            sendSseError(emitter, ex);
            emitter.complete();
          }
        });
    return emitter;
  }

  private static String maskClient(String clientKey) {
    if (clientKey == null || clientKey.length() < 8) {
      return "***";
    }
    return clientKey.substring(0, 4) + "…" + clientKey.substring(clientKey.length() - 2);
  }

  private void requireApiKey() {
    String key = properties.getAnthropic().getApiKey();
    if (key == null || key.isBlank()) {
      throw new ApiKeyMissingException();
    }
  }

  private void sendSseError(SseEmitter emitter, Exception ex) {
    try {
      String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
      Map<String, String> payload = Map.of("message", message);
      emitter.send(SseEmitter.event().name("error").data(payload, MediaType.APPLICATION_JSON));
      log.debug("SSE error event sent to client: {}", truncate(message, 500));
    } catch (Exception ignored) {
      log.trace("Could not send SSE error event (client likely gone)");
    }
  }

  private static String truncate(String s, int max) {
    if (s == null) {
      return "";
    }
    return s.length() <= max ? s : s.substring(0, max) + "…";
  }
}
