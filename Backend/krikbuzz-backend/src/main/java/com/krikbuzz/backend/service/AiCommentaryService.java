package com.krikbuzz.backend.service;

import java.util.Optional;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.BallResponse;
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
    @Transactional
    public void generateCommentary(String matchKey, Integer seq) {

        try {
            Optional<Ball> optionalBall =
                    ballRepository.findByMatch_MatchKeyAndSeq(matchKey, seq);

            if (optionalBall.isEmpty()) {
                log.warn("Ball not found for AI commentary: match={}, seq={}",
                        matchKey, seq);
                return;
            }

            Ball ball = optionalBall.get();

            String ballData = String.format(
                    "Match: %s, Innings: %d, Over: %d, Ball: %d, " +
                    "Runs on delivery: %d, Total team runs: %d, " +
                    "Wicket: %s, Legal delivery: %s",
                    matchKey,
                    ball.getInnings(),
                    ball.getOverNumber(),
                    ball.getBallNumber(),
                    ball.getRuns(),
                    ball.getTotalRuns(),
                    Boolean.TRUE.equals(ball.getWicket()),
                    Boolean.TRUE.equals(ball.getLegalDelivery())
            );

            String commentary = aiService.generateCommentary(ballData);

            if (commentary == null || commentary.isBlank()) {
                log.warn("AI returned empty commentary for match={}, seq={}",
                        matchKey, seq);
                return;
            }

            ball.setCommentary(commentary.trim());
            ballRepository.save(ball);

            BallResponse updatedResponse = new BallResponse(
                    ball.getSeq(),
                    ball.getCycleNumber(),
                    ball.getInnings(),
                    ball.getOverNumber(),
                    ball.getBallNumber(),
                    ball.getRuns(),
                    ball.getTotalRuns(),
                    ball.getWicket(),
                    ball.getLegalDelivery(),
                    ball.getCommentary()
            );

            liveUpdateService.publishBall(matchKey, updatedResponse);

            log.info("AI commentary generated for match={}, seq={}",
                    matchKey, seq);

        } catch (Exception ex) {
            log.error("AI commentary failed for match={}, seq={}",
                    matchKey, seq, ex);
        }
    }
}
