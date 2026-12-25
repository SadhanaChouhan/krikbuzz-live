package com.krikbuzz.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.krikbuzz.backend.dto.request.ChatRequest;
import com.krikbuzz.backend.dto.response.ChatMessageResponse;
import com.krikbuzz.backend.service.ChatService;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable("id") String matchKey,
            @Valid @RequestBody ChatRequest request,
            Authentication authentication) {

        ChatMessageResponse response = chatService.sendMessage(
                matchKey,
                authentication.getName(),
                request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ChatMessageResponse>> getChatHistory(
            @PathVariable("id") String matchKey) {

        return ResponseEntity.ok(
                chatService.getChatHistory(matchKey));
    }
}
