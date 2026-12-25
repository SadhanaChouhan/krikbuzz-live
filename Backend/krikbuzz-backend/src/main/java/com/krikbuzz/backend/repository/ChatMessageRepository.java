package com.krikbuzz.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.ChatMessage;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findTop50ByMatch_MatchKeyOrderByCreatedAtDesc(
            String matchKey
    );
}
