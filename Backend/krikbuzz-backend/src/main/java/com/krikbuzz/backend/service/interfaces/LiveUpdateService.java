
package com.krikbuzz.backend.service.interfaces;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;

public interface LiveUpdateService {

    void publishBall(String matchKey, BallResponse ball);

    void publishScoreboard(
            String matchKey,
            ScoreboardResponse scoreboard);
}

