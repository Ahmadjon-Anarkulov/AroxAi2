package com.aroxai.aroxai.service;

import com.aroxai.aroxai.config.AroxAiProperties;
import com.aroxai.aroxai.dto.ChatMessageDto;
import com.aroxai.aroxai.dto.ChatStreamRequest;
import com.aroxai.aroxai.exception.AnthropicApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * Anthropic Messages API — streaming (SSE) and blocking calls. Parses SSE frames separated by a
 * blank line; joins multiple {@code data:} lines with {@code \n} per SSE spec.
 */
@Service
public class AnthropicClient {

  private static final Logger log = LoggerFactory.getLogger(AnthropicClient.class);

  private final AroxAiProperties properties;
  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  public AnthropicClient(AroxAiProperties properties, ObjectMapper objectMapper) {
    this.properties = properties;
    this.objectMapper = objectMapper;
    this.httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
  }

  public void streamMessages(ChatStreamRequest request, String model, Consumer<String> onText) {
    try {
      streamMessagesInternal(request, model, onText);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException("Interrupted while streaming", e);
    } catch (IOException e) {
      throw new RuntimeException("Anthropic stream I/O error", e);
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("Anthropic stream failed", e);
    }
  }

  private void streamMessagesInternal(ChatStreamRequest request, String model, Consumer<String> onText)
      throws Exception {
    String apiKey = properties.getAnthropic().getApiKey();
    String url = trimSlash(properties.getAnthropic().getBaseUrl()) + "/v1/messages";
    String body = buildStreamingBody(request, model);

    log.info(
        "Anthropic stream start: model={}, messages={}, maxTokens={}, hasSystem={}",
        model,
        request.getMessages() != null ? request.getMessages().size() : 0,
        request.getMaxTokens() != null ? request.getMaxTokens() : properties.getChat().getDefaultMaxTokens(),
        request.getSystem() != null && !request.getSystem().isBlank());
    log.debug("Anthropic request body (truncated): {}", truncateForLog(body, 2000));

    HttpRequest httpRequest =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofMinutes(15))
            .header("x-api-key", apiKey)
            .header("anthropic-version", properties.getAnthropic().getApiVersion())
            .header("Content-Type", "application/json; charset=UTF-8")
            .header("Accept", "text/event-stream")
            .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
            .build();

    HttpResponse<InputStream> response =
        httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());

    int status = response.statusCode();
    log.info("Anthropic HTTP status: {}", status);

    if (status != 200) {
      String err = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
      log.warn("Anthropic error body (truncated): {}", truncateForLog(err, 4000));
      throw new AnthropicApiException(status, err);
    }

    int[] textDeltaCount = {0};
    int[] rawEventCount = {0};

    try (BufferedReader reader =
        new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
      StringBuilder dataBlock = new StringBuilder();
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.isEmpty()) {
          flushSseDataBlock(dataBlock, onText, rawEventCount, textDeltaCount);
          continue;
        }
        if (line.startsWith(":")) {
          continue;
        }
        if (line.startsWith("data:")) {
          if (dataBlock.length() > 0) {
            dataBlock.append('\n');
          }
          dataBlock.append(line.length() > 5 ? line.substring(5).stripLeading() : "");
        } else if (line.startsWith("event:")) {
          log.trace("Anthropic SSE line (non-data): {}", truncateForLog(line, 500));
        }
      }
      flushSseDataBlock(dataBlock, onText, rawEventCount, textDeltaCount);
    }

    log.info(
        "Anthropic stream finished: rawJsonEvents={}, textDeltas={}",
        rawEventCount[0],
        textDeltaCount[0]);
    if (textDeltaCount[0] == 0) {
      log.warn("Anthropic returned no text deltas — check model id, API version, and error logs above");
    }
  }

  private void flushSseDataBlock(
      StringBuilder dataBlock, Consumer<String> onText, int[] rawEventCount, int[] textDeltaCount)
      throws Exception {
    if (dataBlock.length() == 0) {
      return;
    }
    String raw = dataBlock.toString().trim();
    dataBlock.setLength(0);
    if (raw.isEmpty() || "[DONE]".equals(raw)) {
      return;
    }
    rawEventCount[0]++;
    if (log.isTraceEnabled()) {
      log.trace("Anthropic SSE JSON payload: {}", truncateForLog(raw, 1500));
    }
    processEventJson(raw, onText, textDeltaCount);
  }

  private void processEventJson(String json, Consumer<String> onText, int[] textDeltaCount) throws Exception {
    JsonNode node;
    try {
      node = objectMapper.readTree(json);
    } catch (Exception e) {
      log.debug("Skip non-JSON SSE payload: {}", rawPreview(json));
      return;
    }
    String type = node.path("type").asText("");
    if ("error".equals(type)) {
      String msg = node.path("error").path("message").asText("Unknown Anthropic error");
      log.error("Anthropic stream error event: {}", msg);
      throw new AnthropicApiException(502, msg);
    }
    if ("content_block_delta".equals(type)) {
      JsonNode delta = node.path("delta");
      String deltaType = delta.path("type").asText("");
      if ("text_delta".equals(deltaType)) {
        String text = delta.path("text").asText("");
        if (!text.isEmpty()) {
          textDeltaCount[0]++;
          onText.accept(text);
        }
      }
    }
  }

  /** Non-streaming completion; returns assistant plain text */
  public String completeBlocking(
      String model,
      String system,
      List<ChatMessageDto> messages,
      int maxTokens,
      double temperature) {
    try {
      return completeBlockingInternal(model, system, messages, maxTokens, temperature);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException("Interrupted", e);
    } catch (IOException e) {
      throw new RuntimeException("Anthropic request I/O error", e);
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("Anthropic request failed", e);
    }
  }

  private String completeBlockingInternal(
      String model,
      String system,
      List<ChatMessageDto> messages,
      int maxTokens,
      double temperature)
      throws Exception {
    String apiKey = properties.getAnthropic().getApiKey();
    String url = trimSlash(properties.getAnthropic().getBaseUrl()) + "/v1/messages";

    ObjectNode root = objectMapper.createObjectNode();
    root.put("model", model);
    root.put("max_tokens", maxTokens);
    root.put("temperature", temperature);
    root.put("stream", false);
    if (system != null && !system.isBlank()) {
      root.put("system", system);
    }
    root.set("messages", toAnthropicMessages(messages));

    String json = objectMapper.writeValueAsString(root);
    log.debug("Anthropic blocking request (truncated): {}", truncateForLog(json, 2000));

    HttpRequest httpRequest =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(120))
            .header("x-api-key", apiKey)
            .header("anthropic-version", properties.getAnthropic().getApiVersion())
            .header("Content-Type", "application/json; charset=UTF-8")
            .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
            .build();

    HttpResponse<String> response =
        httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

    if (response.statusCode() != 200) {
      log.warn("Anthropic blocking error: status={}, body={}", response.statusCode(), truncateForLog(response.body(), 4000));
      throw new AnthropicApiException(response.statusCode(), response.body());
    }

    JsonNode node = objectMapper.readTree(response.body());
    JsonNode content = node.path("content");
    if (content.isArray() && content.size() > 0) {
      JsonNode first = content.get(0);
      if (first.path("type").asText().equals("text")) {
        return first.path("text").asText("").trim();
      }
    }
    return "";
  }

  private String buildStreamingBody(ChatStreamRequest request, String model) throws Exception {
    ObjectNode root = objectMapper.createObjectNode();
    root.put("model", model);
    int max =
        request.getMaxTokens() != null
            ? request.getMaxTokens()
            : properties.getChat().getDefaultMaxTokens();
    root.put("max_tokens", Math.min(Math.max(max, 1), 128_000));
    double temp =
        request.getTemperature() != null
            ? request.getTemperature()
            : properties.getChat().getDefaultTemperature();
    root.put("temperature", Math.min(Math.max(temp, 0.0), 1.0));
    root.put("stream", true);
    if (request.getSystem() != null && !request.getSystem().isBlank()) {
      root.put("system", request.getSystem());
    }
    root.set("messages", toAnthropicMessages(request.getMessages()));
    return objectMapper.writeValueAsString(root);
  }

  /** Each message uses content as an array of text blocks (Messages API). */
  private ArrayNode toAnthropicMessages(List<ChatMessageDto> messages) {
    ArrayNode arr = objectMapper.createArrayNode();
    for (ChatMessageDto m : messages) {
      ObjectNode o = objectMapper.createObjectNode();
      o.put("role", m.getRole().toLowerCase());
      ArrayNode content = objectMapper.createArrayNode();
      ObjectNode textBlock = objectMapper.createObjectNode();
      textBlock.put("type", "text");
      textBlock.put("text", m.getContent() == null ? "" : m.getContent());
      content.add(textBlock);
      o.set("content", content);
      arr.add(o);
    }
    return arr;
  }

  private static String trimSlash(String base) {
    if (base == null || base.isEmpty()) {
      return "https://api.anthropic.com";
    }
    return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
  }

  private static String rawPreview(String s) {
    if (s == null) {
      return "";
    }
    String t = s.replaceAll("\\s+", " ").trim();
    return t.length() > 200 ? t.substring(0, 200) + "…" : t;
  }

  private static String truncateForLog(String s, int max) {
    if (s == null) {
      return "";
    }
    return s.length() <= max ? s : s.substring(0, max) + "…";
  }
}
