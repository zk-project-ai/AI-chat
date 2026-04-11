package com.aichat.model;

/**
 * 用户提交自定义模型的请求体
 */
public class ModelRegistrationRequest {

    /** 唯一标识（用户自定义，如 "my-custom-model"） */
    private String id;

    /** 显示名称 */
    private String name;

    /** 提供商名称 */
    private String provider;

    /** API Base URL */
    private String baseUrl;

    /** 模型名称 */
    private String model;

    /** API Key（明文传入，不存环境变量） */
    private String apiKey;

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

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
}
