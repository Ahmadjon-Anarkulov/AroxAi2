package com.aroxai.aroxai.exception;

public class ApiKeyMissingException extends RuntimeException {

  public ApiKeyMissingException() {
    super("ANTHROPIC_API_KEY is not configured. Set the environment variable or aroxai.anthropic.api-key in application.yml.");
  }
}
