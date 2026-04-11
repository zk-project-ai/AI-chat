package com.aichat.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI OpenAI 客户端配置
 * 
 * 这里创建一个默认的 OpenAiApi Bean，但实际使用中我们
 * 通过 ModelRouterService 动态创建独立的 OpenAiChatModel 实例，
 * 每个实例对应不同的 provider/base-url/model。
 * 
 * 这个默认 Bean 仅作为 Spring AI 自动配置的 fallback。
 */
@Configuration
public class OpenAiClientConfig {

    @Bean
    public OpenAiApi defaultOpenAiApi() {
        return OpenAiApi.builder()
                .baseUrl("https://api.openai.com/v1")
                .apiKey(System.getenv().getOrDefault("OPENAI_API_KEY", "placeholder"))
                .build();
    }

    @Bean
    public ChatModel defaultChatModel(OpenAiApi openAiApi) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model("gpt-3.5-turbo")
                .build();
        return OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(options)
                .build();
    }
}
