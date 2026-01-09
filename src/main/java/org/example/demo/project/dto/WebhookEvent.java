package org.example.demo.project.dto;

import lombok.Data;

import java.util.Map;

@Data
public class WebhookEvent {
    private String entity;
    private String accountId;
    private String event;
    private String[] contains;
    private Map<String, Object> payload;
    private Long createdAt;
}