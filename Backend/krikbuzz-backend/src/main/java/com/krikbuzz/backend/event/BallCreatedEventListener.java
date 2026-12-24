package com.krikbuzz.backend.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;
import com.krikbuzz.backend.service.interfaces.MatchService;
import com.krikbuzz.backend.service.interfaces.PredictionScoringService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BallCreatedEventListener {

    private final LiveUpdateService liveUpdateService;
    private final MatchService matchService;
    private final PredictionScoringService predictionScoringService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBallCreated(BallCreatedEvent event) {

        // Publish ball first to preserve the existing M3 flow.
        liveUpdateService.publishBall(
                event.getMatchKey(),
                event.getBallResponse());

        ScoreboardResponse scoreboard =
                matchService.getCurrentScoreboard(event.getMatchKey());

        liveUpdateService.publishScoreboard(
                event.getMatchKey(),
                scoreboard);

        // Score predictions after the ball has been committed.
        predictionScoringService.scoreCompletedOver(
                event.getMatchKey(),
                event.getBallResponse().getSeq());
    }
}

