package com.aichat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;

/**
 * @author zhaokai
 * @since TODO
 */
@SpringBootTest
public class TestOllama {

    @Autowired
    private OpenAiChatModel baseChatModel;

    @Autowired
    private OpenAiApi baseOpenAiApi;



    @Test
    public void testOllama() {
        OpenAiApi api = baseOpenAiApi.mutate().baseUrl("http://172.20.10.10:11434").build();
        ChatModel ollama = baseChatModel.mutate()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder().model("deepseek-r1:1.5b").build())
                .build();

        ChatResponse response = ollama.call(
                new Prompt("How many letter 'r' are in the word 'strawberry'?"));

// Access the reasoning process from metadata
        String reasoning = response.getResult().getMetadata().get("reasoningContent");
        if (reasoning != null && !reasoning.isEmpty()) {
            System.out.println("Model's reasoning process:");
            System.out.println(reasoning);
        }

// Get the final answer
        String answer = response.getResult().getOutput().getText();
        System.out.println("Answer: " + answer);
    }

}
