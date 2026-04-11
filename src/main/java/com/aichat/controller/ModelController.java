package com.aichat.controller;

import com.aichat.model.ModelConfig;
import com.aichat.model.ModelRegistrationRequest;
import com.aichat.service.ModelRouterService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * 模型管理 API
 * 
 * GET    /api/models              - 获取所有可用模型
 * GET    /api/models/{id}         - 获取单个模型详情
 * POST   /api/models              - 注册自定义模型（热注册）
 * DELETE /api/models/{id}         - 注销模型
 */
@RestController
@RequestMapping("/api/models")
public class ModelController {

    private final ModelRouterService modelRouterService;

    public ModelController(ModelRouterService modelRouterService) {
        this.modelRouterService = modelRouterService;
    }

    /**
     * 获取所有可用模型列表
     */
    @GetMapping
    public ResponseEntity<List<ModelConfig>> listModels() {
        return ResponseEntity.ok(modelRouterService.getAvailableModels());
    }

    /**
     * 获取单个模型详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getModel(@PathVariable String id) {
        if (!modelRouterService.hasModel(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Model not found: " + id));
        }

        // 返回配置信息（不暴露 API Key）
        ModelConfig config = modelRouterService.getAvailableModels().stream()
                .filter(m -> m.getId().equals(id))
                .findFirst()
                .orElse(null);

        if (config == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Model config not found: " + id));
        }

        return ResponseEntity.ok(config);
    }

    /**
     * 注册自定义模型（运行时热注册，无需重启）
     */
    @PostMapping
    public ResponseEntity<?> registerModel(@RequestBody ModelRegistrationRequest request) {
        // 检查 ID 是否已存在
        if (modelRouterService.hasModel(request.getId())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Model already exists: " + request.getId()));
        }

        try {
            // 构建 ModelConfig（标记为自定义）
            ModelConfig config = new ModelConfig();
            config.setId(request.getId());
            config.setName(request.getName());
            config.setProvider(request.getProvider() != null ? request.getProvider() : "Custom");
            config.setBaseUrl(request.getBaseUrl());
            config.setModel(request.getModel());
            config.setApiKeyEnv(null);  // 自定义模型不使用环境变量
            config.setEnabled(true);
            config.setCustom(true);

            // 使用明文 API Key 注册
            modelRouterService.registerModelWithApiKey(config, request.getApiKey());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "message", "Model registered successfully",
                            "id", request.getId()
                    ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to register model: " + e.getMessage()));
        }
    }

    /**
     * 注销模型
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> unregisterModel(@PathVariable String id) {
        if (!modelRouterService.hasModel(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Model not found: " + id));
        }

        modelRouterService.unregisterModel(id);

        return ResponseEntity.ok(Map.of(
                "message", "Model unregistered successfully",
                "id", id
        ));
    }
}
