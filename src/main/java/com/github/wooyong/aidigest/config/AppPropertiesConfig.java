package com.github.wooyong.aidigest.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AppSchedulerProperties.class, NewsletterProperties.class})
public class AppPropertiesConfig {
}
