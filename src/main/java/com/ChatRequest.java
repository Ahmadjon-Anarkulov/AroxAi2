package com.aroxai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {
    private List<Map<String, String>> messages;
    private String model;
    private Integer maxTokens;
    private Double temperature;
    private String system;
}

@Data
@NoArgsConstructor
@AllArgsConstructor
class Model {
    public String id;
    public String label;
}
