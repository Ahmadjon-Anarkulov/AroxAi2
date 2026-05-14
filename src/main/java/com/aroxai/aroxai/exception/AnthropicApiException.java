package com.aroxai.aroxai.exception;

public class AnthropicApiException extends RuntimeException {

  private final int statusCode;

  public AnthropicApiException(int statusCode, String body) {
    super("Anthropic API error (" + statusCode + "): " + truncate(body));
    this.statusCode = statusCode;
  }

  public int getStatusCode() {
    return statusCode;
  }

  private static String truncate(String body) {
    if (body == null) {
      return "";
    }
    String t = body.replaceAll("\\s+", " ").trim();
    return t.length() > 800 ? t.substring(0, 800) + "…" : t;
  }
}
