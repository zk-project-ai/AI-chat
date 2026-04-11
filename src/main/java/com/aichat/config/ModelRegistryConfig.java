package com.aichat.config;

import com.aichat.model.ModelConfig;
import com.aichat.model.ModelRegistryProperties;
import com.aichat.service.ModelRouterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * 模型注册配置类
 * 
 * 启动时从 application.yml 读取预置模型配置，
 * 并注册到 ModelRouterService 中。
 */
@Configuration
@EnableConfigurationProperties(ModelRegistryProperties.class)
public class ModelRegistryConfig {

    private static final Logger log = LoggerFactory.getLogger(ModelRegistryConfig.class);

    private final ModelRegistryProperties properties;
    private final ModelRouterService modelRouterService;

    public ModelRegistryConfig(ModelRegistryProperties properties,
                               ModelRouterService modelRouterService) {
        this.properties = properties;
        this.modelRouterService = modelRouterService;
    }

    @PostConstruct
    public void init() {
        log.info("=== Initializing AI Model Registry ===");

        // 注册所有预置模型
        for (ModelConfig config : properties.getAllEnabled()) {
            try {
                modelRouterService.registerModel(config);
                log.info("  ✓ Registered: {} ({})", config.getName(), config.getId());
            } catch (Exception e) {
                log.warn("  ✗ Failed to register {}: {}", config.getId(), e.getMessage());
            }
        }

        log.info("=== Model Registry initialized: {} models ===",
                modelRouterService.getAvailableModels().size());
    }
}
