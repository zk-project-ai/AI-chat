package com.aichat.model;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 读取 application.yml 中 ai-models.* 配置
 */
@ConfigurationProperties("ai-models")
public class ModelRegistryProperties {

    /** 预置模型列表 */
    private List<ModelConfig> presets = new ArrayList<>();

    /** 用户自定义模型列表（运行时可追加） */
    private List<ModelConfig> custom = new ArrayList<>();

    public List<ModelConfig> getPresets() { return presets; }
    public void setPresets(List<ModelConfig> presets) {
        this.presets = presets;
    }

    public List<ModelConfig> getCustom() { return custom; }
    public void setCustom(List<ModelConfig> custom) { this.custom = custom; }

    /**
     * 获取所有启用的模型（预置 + 自定义）
     */
    public List<ModelConfig> getAllEnabled() {
        List<ModelConfig> all = new ArrayList<>();
        presets.stream().filter(ModelConfig::isEnabled).forEach(all::add);
        custom.stream().filter(ModelConfig::isEnabled).forEach(all::add);
        return all;
    }
}
