package com.aroxai.aroxai;

import com.aroxai.aroxai.config.AroxAiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AroxAiProperties.class)
public class AroxAiApplication {

  public static void main(String[] args) {
    SpringApplication.run(AroxAiApplication.class, args);
  }
}
