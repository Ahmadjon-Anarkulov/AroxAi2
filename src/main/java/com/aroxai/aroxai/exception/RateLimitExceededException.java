package com.aroxai.aroxai.exception;

public class RateLimitExceededException extends RuntimeException {

  public RateLimitExceededException() {
    super("Too many requests. Please wait a moment and try again.");
  }
}
