package com.aichat.controller;

import com.aichat.service.ModelRouterService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;

/**
 * 聊天 API
 * 
 * POST /api/chat          - 普通对话（非流式）
 * POST /api/chat/stream   - 流式对话（SSE）
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ModelRouterService modelRouterService;

    public ChatController(ModelRouterService modelRouterService) {
        this.modelRouterService = modelRouterService;
    }

    /**
     * 非流式聊天
     */
    @PostMapping
    public ResponseEntity<?> chat(@RequestBody ChatRequest request) {
        try {
            ChatModel chatModel = modelRouterService.getModel(request.getModelId());

            Message userMessage = new UserMessage(request.getMessage());
            ChatResponse response = chatModel.call(new Prompt(List.of(userMessage)));

            String result = response.getResult().getOutput().getText();

            return ResponseEntity.ok(Map.of(
                    "modelId", request.getModelId(),
                    "content", result
            ));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Chat failed: " + e.getMessage()));
        }
    }

    /**
     * 流式聊天（SSE）
     */
    @PostMapping("/stream")
    public SseEmitter chatStream(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(60_000L);  // 60s 超时

        CompletableFuture.runAsync(() -> {
            try {
                ChatModel chatModel = modelRouterService.getModel(request.getModelId());
                Message userMessage = new UserMessage(request.getMessage());

                chatModel.stream(new Prompt(List.of(userMessage)))
                        .doOnNext(response -> {
                            try {
                                String text = response.getResult().getOutput().getText();
                                if (text != null && !text.isEmpty()) {
                                    emitter.send(SseEmitter.event()
                                            .name("chunk")
                                            .data(Map.of("content", text)));
                                }
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        })
                        .doOnComplete(() -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("done")
                                        .data(Map.of("done", true)));
                                emitter.complete();
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        })
                        .doOnError(emitter::completeWithError)
                        .subscribe();

            } catch (NoSuchElementException e) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data(Map.of("error", e.getMessage())));
                } catch (IOException ex) {
                    // ignore
                }
                emitter.completeWithError(e);
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data(Map.of("error", "Stream failed: " + e.getMessage())));
                } catch (IOException ex) {
                    // ignore
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /**
     * 聊天请求体
     */
    public static class ChatRequest {
        private String modelId;
        private String message;

        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
