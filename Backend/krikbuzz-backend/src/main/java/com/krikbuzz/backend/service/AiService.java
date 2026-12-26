package com.krikbuzz.backend.service;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class AiService {

    private static final Pattern LOCAL_ABUSE_PATTERN = Pattern.compile(
            "(?i)\\b(fuck|fucking|shit|bitch|bastard|asshole|dick|cunt|slut|whore|idiot|moron|stupid|dumbass|kill\\s+yourself|kys|hate\\s+you|go\\s+die|loser|scum|trash\\s+human|racist|slur)\\b"
    );

    private final RestClient groqRestClient;
    private final boolean aiEnabled;

    public AiService(
            RestClient groqRestClient,
            @Value("${groq.api-key:}") String apiKey) {
        this.groqRestClient = groqRestClient;
        this.aiEnabled = apiKey != null && !apiKey.isBlank();
    }

    public boolean isAiEnabled() {
        return aiEnabled;
    }

    private String callAi(String systemPrompt, String userPrompt, int maxTokens) {
        if (!aiEnabled) {
            throw new IllegalStateException("GROQ_API_KEY is not configured");
        }

        Map<String, Object> request = Map.of(
                "model", "openai/gpt-oss-120b",
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.2,
                "max_tokens", maxTokens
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
        Object content = message != null ? message.get("content") : null;

        if (content == null || content.toString().isBlank()) {
            throw new IllegalStateException("AI returned empty message content");
        }

        return content.toString().trim();
    }

    public boolean isAbusive(String message) {
        if (message == null || message.isBlank()) {
            return false;
        }

        if (LOCAL_ABUSE_PATTERN.matcher(message).find()) {
            return true;
        }

        if (!aiEnabled) {
            return false;
        }

        try {
            String result = callAi(
                    "You are a cricket live chat moderation classifier. "
                            + "Return ONLY the single word SAFE or ABUSE. "
                            + "Mark insults, profanity, hate speech, threats, harassment, "
                            + "and abusive content as ABUSE. Friendly sports banter is SAFE.",
                    message,
                    16);

            return result.toUpperCase().contains("ABUSE");
        } catch (Exception ex) {
            log.warn("AI moderation call failed, falling back to local filter: {}", ex.getMessage());
            return false;
        }
    }

    public String generateCommentary(String ballData) {
        return callAi(
                "You are a live cricket commentator. Write exactly ONE short, vivid commentary sentence "
                        + "using ONLY the supplied ball data. Never invent events, players, shot types not implied, or statistics.",
                ballData,
                80);
    }

    public String askMatch(String matchData, String question) {
        return callAi(
                "You are the Krikbuzz Live match assistant. Answer ONLY using the supplied match data. "
                        + "NEVER invent any number, player, stat, or fact not explicitly present in the match data. "
                        + "If the stored match data does not contain the information needed to answer, respond with: "
                        + "\"I don't have enough match data to answer that.\"",
                "MATCH DATA:\n" + matchData + "\n\nQUESTION:\n" + question,
                220);
    }

    public String generateInningsSummary(String inningsData) {
        return callAi(
                "You are a cricket analyst. Based ONLY on the supplied innings data, write a concise innings summary "
                        + "and exactly 3 bullet highlights. Never invent any numbers or players.\n"
                        + "Format strictly as:\n"
                        + "SUMMARY: <1-2 sentence summary>\n"
                        + "H1: <highlight 1>\n"
                        + "H2: <highlight 2>\n"
                        + "H3: <highlight 3>",
                inningsData,
                240);
    }
}
