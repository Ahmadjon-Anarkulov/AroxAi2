package com.aroxai.aroxai.exception;

public class InvalidModelException extends RuntimeException {

  public InvalidModelException(String modelId) {
    super("Model is not allowed: " + modelId);
  }
}
