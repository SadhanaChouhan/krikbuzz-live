package com.krikbuzz.backend.service;

import java.util.Map;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AiService {

    private final RestClient groqRestClient;

    public AiService(RestClient groqRestClient) {
        this.groqRestClient = groqRestClient;
    }

    private String callAi(String systemPrompt, String userPrompt) {

        Map<String, Object> request = Map.of(
                "model", "openai/gpt-oss-120b",
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.2,
                "max_tokens", 200
        );

        Map<?, ?> response = groqRestClient.post()
                .uri("/chat/completions")
                .body(request)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException("Empty AI response");
        }

        List<?> choices = (List<?>) response.get("choices");

        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("AI returned no choices");
        }

        Map<?, ?> choice = (Map<?, ?>) choices.get(0);
        Map<?, ?> message = (Map<?, ?>) choice.get("message");

        return message.get("content").toString().trim();
    }

    public boolean isAbusive(String message) {

        String result = callAi(
                "You are a cricket live chat moderation classifier. " +
                "Return only SAFE or ABUSE. Mark insults, hate speech, " +
                "threats, harassment and abusive content as ABUSE.",
                message
        );

        return result.equalsIgnoreCase("ABUSE");
    }

    public String generateCommentary(String ballData) {

        return callAi(
                "You are a cricket commentator. Write one short " +
                "commentary line using only the supplied ball data. " +
                "Never invent events, players or statistics.",
                ballData
        );
    }

    public String askMatch(String matchData, String question) {

        return callAi(
                "You are Krikbuzz match assistant. Answer only using " +
                "the supplied match data. Never invent scores or stats. " +
                "If the answer is unavailable, say: " +
                "I don't have enough match data to answer that.",
                "MATCH DATA:\n" + matchData +
                "\nQUESTION:\n" + question
        );
    }
}
