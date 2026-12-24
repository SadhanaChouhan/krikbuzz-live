
package com.krikbuzz.backend.service.impl;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LiveUpdateServiceImpl implements LiveUpdateService {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void publishBall(String matchKey, BallResponse ball) {

        messagingTemplate.convertAndSend(
                "/topic/matches/" + matchKey + "/balls",
                ball);
    }

    @Override
    public void publishScoreboard(
            String matchKey,
            ScoreboardResponse scoreboard) {

        messagingTemplate.convertAndSend(
                "/topic/matches/" + matchKey + "/scoreboard",
                scoreboard);
    }
}
