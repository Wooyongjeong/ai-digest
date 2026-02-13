package com.github.wooyong.aidigest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.scheduler")
public record AppSchedulerProperties(String timezone, String morningCron) {
}
