package com.krikbuzz.backend.service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.request.ChatRequest;
import com.krikbuzz.backend.dto.response.ChatMessageResponse;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final AiService aiService;
    private final LiveUpdateService liveUpdateService;

    private final Map<String, Deque<Instant>> rateLimits = new ConcurrentHashMap<>();

    public ChatService(
            ChatMessageRepository chatRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            AiService aiService,
            LiveUpdateService liveUpdateService) {
        this.chatRepository = chatRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.aiService = aiService;
        this.liveUpdateService = liveUpdateService;
    }

    @Transactional
    public ChatMessageResponse sendMessage(
            String matchKey,
            String email,
            ChatRequest request) {

        String text = request.getText().trim();

        if (text.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }

        checkRateLimit(email);

        if (aiService.isAbusive(text)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Message blocked by AI moderation");
        }

        var match = matchRepository.findByMatchKey(matchKey)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        ChatMessage message = new ChatMessage();
        message.setMatch(match);
        message.setUser(user);
        message.setText(text);

        ChatMessage saved = chatRepository.save(message);

        ChatMessageResponse response = ChatMessageResponse.from(saved);

        liveUpdateService.publishChat(matchKey, response);

        return response;
    }

    private void checkRateLimit(String email) {
        Deque<Instant> timestamps = rateLimits.computeIfAbsent(
                email, key -> new ArrayDeque<>());

        synchronized (timestamps) {
            Instant now = Instant.now();
            Instant cutoff = now.minusSeconds(10);

            while (!timestamps.isEmpty()
                    && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }

            if (timestamps.size() >= 5) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Maximum 5 chat messages per 10 seconds");
            }

            timestamps.addLast(now);
        }
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getChatHistory(String matchKey) {

        if (!matchRepository.existsByMatchKey(matchKey)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Match not found");
        }

        List<ChatMessage> messages = chatRepository.findTop50ByMatch_MatchKeyOrderByCreatedAtDesc(
                matchKey);

        List<ChatMessageResponse> chronological = new java.util.ArrayList<>(
                messages.stream().map(ChatMessageResponse::from).toList());
        Collections.reverse(chronological);

        return chronological;
    }
}
