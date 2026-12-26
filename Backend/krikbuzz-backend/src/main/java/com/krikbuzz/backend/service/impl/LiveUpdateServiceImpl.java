package com.krikbuzz.backend.service.impl;

import org.springframework.stereotype.Service;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.ChatMessageResponse;
import com.krikbuzz.backend.dto.response.InningsSummaryResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;
import com.krikbuzz.backend.websocket.MatchWebSocketHandler;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LiveUpdateServiceImpl implements LiveUpdateService {

    private final MatchWebSocketHandler webSocketHandler;

    @Override
    public void publishBall(String matchKey, BallResponse ball) {
        webSocketHandler.broadcastBall(matchKey, ball);
    }

    @Override
    public void publishCommentaryUpdate(String matchKey, Integer seq, String commentary) {
        webSocketHandler.broadcastCommentaryUpdate(matchKey, seq, commentary);
    }

    @Override
    public void publishScoreboard(String matchKey, ScoreboardResponse scoreboard) {
        webSocketHandler.broadcastScoreboard(matchKey, scoreboard);
    }

    @Override
    public void publishChat(String matchKey, ChatMessageResponse chatMessage) {
        webSocketHandler.broadcastChat(matchKey, chatMessage);
    }

    @Override
    public void publishInningsSummary(String matchKey, InningsSummaryResponse summary) {
        webSocketHandler.broadcastInningsSummary(matchKey, summary);
    }
}
