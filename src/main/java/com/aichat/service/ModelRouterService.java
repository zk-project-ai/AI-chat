package com.aichat.service;

import com.aichat.model.ModelConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型路由服务 — 核心组件
 * 
 * 设计思路：
 * 1. 所有 OpenAI 兼容的提供商共享同一个 spring-ai-openai 依赖
 * 2. 每个模型独立创建 OpenAiApi + OpenAiChatModel 实例
 * 3. 通过 modelId 路由到对应的 ChatModel
 * 4. 支持运行时热注册/注销，无需重启
 */
@Service
public class ModelRouterService {

    @Autowired
    private OpenAiChatModel baseChatModel;

    @Autowired
    private OpenAiApi baseOpenAiApi;

    private static final Logger log = LoggerFactory.getLogger(ModelRouterService.class);

    /** modelId -> ChatModel 实例 */
    private final Map<String, ChatModel> modelRegistry = new ConcurrentHashMap<>();

    /** modelId -> ModelConfig 配置 */
    private final Map<String, ModelConfig> configRegistry = new ConcurrentHashMap<>();

    /**
     * 注册一个模型（支持启动时和运行时调用）
     */
    public synchronized void registerModel(ModelConfig config) {
        String apiKey = resolveApiKey(config);

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                "API key not found for model '%s'. Set env variable: %s"
                    .formatted(config.getId(), config.getApiKeyEnv()));
        }

        // 为每个模型创建独立的 OpenAiApi 实例
        OpenAiApi api = baseOpenAiApi.mutate()
                .baseUrl(config.getBaseUrl())
                .apiKey(apiKey)
                .build();

//        OpenAiApi api = OpenAiApi.builder()
//                .baseUrl(config.getBaseUrl())
//                .apiKey(apiKey)
//                .build();

        // 创建 ChatModel 实例
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(config.getModel())
                .build();

        ChatModel chatModel = baseChatModel.mutate()
                .openAiApi(api)
                .defaultOptions(options)
                .build();

//        ChatModel chatModel = OpenAiChatModel.builder()
//                .openAiApi(api)
//                .defaultOptions(options)
//                .build();

        modelRegistry.put(config.getId(), chatModel);
        configRegistry.put(config.getId(), config);

        log.info("Registered model: {} -> {} ({})", config.getId(), config.getName(), config.getBaseUrl());
    }

    /**
     * 使用明文 API Key 注册模型（用于运行时自定义模型）
     */
    public synchronized void registerModelWithApiKey(ModelConfig config, String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be empty");
        }

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(apiKey)
                .build();

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(config.getModel())
                .build();
        ChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(options)
                .build();

        modelRegistry.put(config.getId(), chatModel);
        configRegistry.put(config.getId(), config);

        log.info("Registered custom model: {} -> {} ({})", config.getId(), config.getName(), config.getBaseUrl());
    }

    /**
     * 根据 modelId 获取 ChatModel
     */
    public ChatModel getModel(String modelId) {
        ChatModel model = modelRegistry.get(modelId);
        if (model == null) {
            throw new NoSuchElementException("Model not found: " + modelId
                + ". Available: " + modelRegistry.keySet());
        }
        return model;
    }

    /**
     * 注销模型
     */
    public synchronized void unregisterModel(String modelId) {
        modelRegistry.remove(modelId);
        configRegistry.remove(modelId);
        log.info("Unregistered model: {}", modelId);
    }

    /**
     * 获取所有可用模型列表
     */
    public List<ModelConfig> getAvailableModels() {
        return new ArrayList<>(configRegistry.values());
    }

    /**
     * 检查模型是否存在
     */
    public boolean hasModel(String modelId) {
        return modelRegistry.containsKey(modelId);
    }

    /**
     * 从环境变量解析 API Key
     */
    private String resolveApiKey(ModelConfig config) {
        String envVar = config.getApiKeyEnv();
        if (envVar == null || envVar.isBlank()) {
            return null;
        }
        return System.getenv(envVar);
    }
}
