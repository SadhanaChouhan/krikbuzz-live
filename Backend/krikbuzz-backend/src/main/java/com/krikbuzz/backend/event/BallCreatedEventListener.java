
package com.krikbuzz.backend.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BallCreatedEventListener {

    private final LiveUpdateService liveUpdateService;
    private final MatchService matchService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBallCreated(BallCreatedEvent event) {

        // Publish newly generated ball
        liveUpdateService.publishBall(
                event.getMatchKey(),
                event.getBallResponse());

        // Calculate latest scoreboard after transaction commit
        ScoreboardResponse scoreboard = matchService.getCurrentScoreboard(event.getMatchKey());

        // Publish updated scoreboard
        liveUpdateService.publishScoreboard(
                event.getMatchKey(),
                scoreboard);
    }
}
