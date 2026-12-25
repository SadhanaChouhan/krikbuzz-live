package com.krikbuzz.backend.dto.response;

import java.time.LocalDateTime;

import com.krikbuzz.backend.entity.ChatMessage;

import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class ChatMessageResponse {
    private Long id;
    private String matchKey;
    private String userName;
    private String text;
    private LocalDateTime createdAt;

    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getMatch().getMatchKey(),
                message.getUser().getName(),
                message.getText(),
                message.getCreatedAt()
        );
    }
}
