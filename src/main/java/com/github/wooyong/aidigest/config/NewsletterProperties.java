package com.github.wooyong.aidigest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.newsletter")
public record NewsletterProperties(String generateTopic, String generatedTopic, String dummyApiBaseUrl) {
}
