package com.krikbuzz.backend.service;

import java.util.Optional;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiCommentaryService {

    private final BallRepository ballRepository;
    private final AiService aiService;
    private final LiveUpdateService liveUpdateService;

    @Async("aiTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateCommentary(String matchKey, Integer seq) {
        if (!aiService.isAiEnabled()) {
            return;
        }

        try {
            Optional<Ball> optionalBall =
                    ballRepository.findByMatch_MatchKeyAndSeq(matchKey, seq);

            if (optionalBall.isEmpty()) {
                return;
            }

            Ball ball = optionalBall.get();

            String ballData = String.format(
                    "Match: %s, Innings: %d, Over: %d, Ball: %d, Batter: %s, Bowler: %s, "
                            + "Runs on delivery: %d, Wicket: %s, Legal delivery: %s",
                    matchKey,
                    ball.getInnings(),
                    ball.getOverNumber(),
                    ball.getBallNumber(),
                    ball.getBatter() != null ? ball.getBatter() : "Batter",
                    ball.getBowler() != null ? ball.getBowler() : "Bowler",
                    ball.getRuns(),
                    Boolean.TRUE.equals(ball.getWicket()),
                    Boolean.TRUE.equals(ball.getLegalDelivery()));

            String commentary = aiService.generateCommentary(ballData);

            if (commentary == null || commentary.isBlank()) {
                return;
            }

            String cleaned = commentary.replaceAll("\\s+", " ").trim();
            ball.setCommentary(cleaned);
            ballRepository.save(ball);

            // Publish as a commentary enrichment event so "type": "ball" streams keep strictly increasing seq.
            liveUpdateService.publishCommentaryUpdate(matchKey, ball.getSeq(), cleaned);

        } catch (Exception ex) {
            log.warn("AI commentary skipped for match={}, seq={}: {}",
                    matchKey, seq, ex.getMessage());
        }
    }
}
