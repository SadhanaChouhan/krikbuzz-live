package com.krikbuzz.backend.service.interfaces;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.ChatMessageResponse;
import com.krikbuzz.backend.dto.response.InningsSummaryResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;

public interface LiveUpdateService {

    void publishBall(String matchKey, BallResponse ball);

    void publishCommentaryUpdate(String matchKey, Integer seq, String commentary);

    void publishScoreboard(String matchKey, ScoreboardResponse scoreboard);

    void publishChat(String matchKey, ChatMessageResponse chatMessage);

    void publishInningsSummary(String matchKey, InningsSummaryResponse summary);
}
