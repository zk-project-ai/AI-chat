package com.aichat.model;

/**
 * 模型配置项 — 对应 application.yml 中的 ai-models.presets / ai-models.custom
 */
public class ModelConfig {

    /** 唯一标识，如 "deepseek-chat" */
    private String id;

    /** 显示名称，如 "DeepSeek Chat" */
    private String name;

    /** 提供商名称，如 "DeepSeek" */
    private String provider;

    /** API Base URL，如 "https://api.deepseek.com"（注意：不要带 /v1） */
    private String baseUrl;

    /** 模型名称，如 "deepseek-chat" */
    private String model;

    /** 环境变量名，用于读取 API Key（如 "DEEPSEEK_API_KEY"） */
    private String apiKeyEnv;

    /** 是否启用 */
    private boolean enabled = true;

    /** 是否为用户自定义模型 */
    private boolean custom = false;

    public ModelConfig() {}

    public ModelConfig(String id, String name, String provider, String baseUrl,
                       String model, String apiKeyEnv, boolean enabled, boolean custom) {
        this.id = id;
        this.name = name;
        this.provider = provider;
        this.baseUrl = baseUrl;
        this.model = model;
        this.apiKeyEnv = apiKeyEnv;
        this.enabled = enabled;
        this.custom = custom;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getApiKeyEnv() { return apiKeyEnv; }
    public void setApiKeyEnv(String apiKeyEnv) { this.apiKeyEnv = apiKeyEnv; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }

    @Override
    public String toString() {
        return "ModelConfig{id='%s', name='%s', provider='%s', model='%s'}"
            .formatted(id, name, provider, model);
    }
}
