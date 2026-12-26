package com.krikbuzz.backend.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.service.AiCommentaryService;
import com.krikbuzz.backend.service.InningsSummaryService;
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
    private final AiCommentaryService aiCommentaryService;
    private final InningsSummaryService inningsSummaryService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBallCreated(BallCreatedEvent event) {

        // 1. Immediately publish original ball.
        liveUpdateService.publishBall(
                event.getMatchKey(),
                event.getBallResponse());

        // 2. Publish current scoreboard.
        ScoreboardResponse scoreboard =
                matchService.getCurrentScoreboard(event.getMatchKey());

        liveUpdateService.publishScoreboard(
                event.getMatchKey(),
                scoreboard);

        // 3. Score completed-over predictions.
        predictionScoringService.scoreCompletedOver(
                event.getMatchKey(),
                event.getBallResponse().getSeq());

        // 4. Generate AI commentary asynchronously (never blocks live feed).
        aiCommentaryService.generateCommentary(
                event.getMatchKey(),
                event.getBallResponse().getSeq());

        // 5. Generate AI innings summary with 3 highlights when an innings ends (G2).
        inningsSummaryService.generateIfInningsEnded(
                event.getMatchKey(),
                event.getBallResponse().getSeq());
    }
}
