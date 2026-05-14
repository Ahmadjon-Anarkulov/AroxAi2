package com.aroxai.aroxai.service;

import com.aroxai.aroxai.config.AroxAiProperties;
import com.aroxai.aroxai.dto.ChatMessageDto;
import com.aroxai.aroxai.dto.TitleRequest;
import com.aroxai.aroxai.exception.ApiKeyMissingException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TitleService {

  private final AroxAiProperties properties;
  private final AnthropicClient anthropicClient;
  private final ModelService modelService;

  public TitleService(
      AroxAiProperties properties,
      AnthropicClient anthropicClient,
      ModelService modelService) {
    this.properties = properties;
    this.anthropicClient = anthropicClient;
    this.modelService = modelService;
  }

  public String generateTitle(TitleRequest request) {
    String key = properties.getAnthropic().getApiKey();
    if (key == null || key.isBlank()) {
      throw new ApiKeyMissingException();
    }
    String model = modelService.resolveModelId(request.getModel());
    String system =
        "You name chat conversations. Output a very short title (maximum 6 words), no quotes, "
            + "no emojis, plain text only. Use the same language as the user's text.";

    ChatMessageDto user = new ChatMessageDto();
    user.setRole("user");
    user.setContent(
        "Propose a concise title for a chat that starts with:\\n\\n" + request.getText());

    String raw =
        anthropicClient.completeBlocking(
            model,
            system,
            List.of(user),
            properties.getChat().getTitleMaxTokens(),
            0.4);
    return sanitizeTitle(raw);
  }

  private static String sanitizeTitle(String raw) {
    if (raw == null) {
      return "New chat";
    }
    String t = raw.replace("\"", "").replace("«", "").replace("»", "").trim();
    t = t.lines().findFirst().orElse(t).trim();
    if (t.length() > 80) {
      t = t.substring(0, 80).trim();
    }
    return t.isEmpty() ? "New chat" : t;
  }
}
