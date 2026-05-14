package com.aroxai.controller;

import com.aroxai.config.AppConfig;
import com.aroxai.model.ChatRequest;
import com.aroxai.model.Model;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ChatController {
    @Autowired private AppConfig config;
    private static final HttpClient httpClient = HttpClient.newBuilder().build();
    private static final ObjectMapper mapper = new ObjectMapper();

    @GetMapping("/models")
    public ResponseEntity<List<Model>> getModels() {
        try {
            return ResponseEntity.ok(config.getModels());
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ArrayList<>());
        }
    }

    @PostMapping("/chat/stream")
    public SseEmitter streamChat(@RequestBody ChatRequest req) {
        SseEmitter emitter = new SseEmitter(300_000L);
        new Thread(() -> streamChatAsync(req, emitter)).start();
        return emitter;
    }

    private void streamChatAsync(ChatRequest req, SseEmitter emitter) {
        try {
            String model = req.getModel() != null ? req.getModel() : config.getDefaultModel();
            String apiKey = config.getApiKey();
            
            if (apiKey == null || apiKey.isEmpty()) {
                sendSseError(emitter, "API key not configured");
                return;
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("max_tokens", req.getMaxTokens() != null ? req.getMaxTokens() : config.getDefaultMaxTokens());
            payload.put("temperature", req.getTemperature() != null ? req.getTemperature() : config.getDefaultTemperature());
            payload.put("messages", req.getMessages());
            
            if (req.getSystem() != null && !req.getSystem().isEmpty()) {
                payload.put("system", req.getSystem());
            }

            String jsonBody = mapper.writeValueAsString(payload);
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("https://api.anthropic.com/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofLines())
                .thenAccept(response -> {
                    if (response.statusCode() != 200) {
                        try {
                            sendSseError(emitter, "HTTP " + response.statusCode());
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                        return;
                    }

                    response.body().forEach(line -> {
                        try {
                            if (line.startsWith("data: ")) {
                                String data = line.substring(6);
                                JsonNode obj = mapper.readTree(data);
                                
                                if (obj.has("delta") && obj.get("delta").has("text")) {
                                    String text = obj.get("delta").get("text").asText();
                                    Map<String, String> deltaData = new HashMap<>();
                                    deltaData.put("delta", text);
                                    emitter.send(SseEmitter.event()
                                        .id(String.valueOf(System.nanoTime()))
                                        .name("delta")
                                        .data(mapper.writeValueAsString(deltaData)));
                                }
                                
                                if (obj.has("type") && obj.get("type").asText().equals("message_stop")) {
                                    emitter.send(SseEmitter.event().name("done").data("{}"));
                                }
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
                    
                    try { emitter.complete(); } catch (IOException e) { e.printStackTrace(); }
                })
                .exceptionally(ex -> {
                    try { sendSseError(emitter, ex.getMessage()); } catch (IOException e) { e.printStackTrace(); }
                    return null;
                });
        } catch (Exception e) {
            try { sendSseError(emitter, e.getMessage()); } catch (IOException ex) { ex.printStackTrace(); }
        }
    }

    @PostMapping("/chat/title")
    public ResponseEntity<?> generateTitle(@RequestBody Map<String, Object> req) {
        try {
            Object messagesObj = req.get("messages");
            String content = "Generate a short 5-10 word chat title for a message";
            
            if (messagesObj instanceof List) {
                List<?> messages = (List<?>) messagesObj;
                if (!messages.isEmpty() && messages.get(0) instanceof Map) {
                    Map<?, ?> firstMsg = (Map<?, ?>) messages.get(0);
                    Object msgContent = firstMsg.get("content");
                    if (msgContent != null) {
                        content = "Generate a short 5-10 word title for: " + msgContent.toString().substring(0, Math.min(200, msgContent.toString().length()));
                    }
                }
            }
            
            String apiKey = config.getApiKey();
            if (apiKey == null || apiKey.isEmpty()) {
                return ResponseEntity.status(503).body(Map.of("error", "API key not set"));
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", config.getDefaultModel());
            payload.put("max_tokens", config.getTitleMaxTokens());
            payload.put("messages", List.of(
                Map.of("role", "user", "content", content)
            ));

            String jsonBody = mapper.writeValueAsString(payload);
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("https://api.anthropic.com/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode obj = mapper.readTree(response.body());
                String title = obj.get("content").get(0).get("text").asText();
                String cleanTitle = title.substring(0, Math.min(100, title.length())).trim();
                return ResponseEntity.ok(Map.of("title", cleanTitle));
            }
            
            return ResponseEntity.status(response.statusCode()).body(Map.of("error", "Failed"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    private void sendSseError(SseEmitter emitter, String msg) throws IOException {
        Map<String, String> errorData = new HashMap<>();
        errorData.put("error", msg);
        emitter.send(SseEmitter.event()
            .id(String.valueOf(System.nanoTime()))
            .name("error")
            .data(mapper.writeValueAsString(errorData)));
        emitter.complete();
    }
}
