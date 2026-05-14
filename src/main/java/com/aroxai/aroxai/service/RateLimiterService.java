package com.aroxai.aroxai.service;

import com.aroxai.aroxai.exception.RateLimitExceededException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

  private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

  public void acquire(String key, int maxPerMinute) {
    if (maxPerMinute <= 0) {
      return;
    }
    long now = System.nanoTime();
    long windowNanos = Duration.ofMinutes(1).toNanos();
    Deque<Long> dq = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
    synchronized (dq) {
      while (!dq.isEmpty() && now - dq.peekFirst() > windowNanos) {
        dq.pollFirst();
      }
      if (dq.size() >= maxPerMinute) {
        throw new RateLimitExceededException();
      }
      dq.addLast(now);
    }
  }
}
