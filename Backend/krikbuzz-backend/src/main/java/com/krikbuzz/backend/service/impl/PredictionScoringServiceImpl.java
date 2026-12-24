package com.krikbuzz.backend.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.service.interfaces.PredictionScoringService;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PredictionScoringServiceImpl implements PredictionScoringService {

    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scoreCompletedOver(String matchKey, Integer seq) {

        Ball latestBall = ballRepository
                .findByMatch_MatchKeyAndSeq(matchKey, seq)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Ball not found for sequence: " + seq));

        int cycle = latestBall.getCycleNumber();
        int innings = latestBall.getInnings();
        int over = latestBall.getOverNumber();

        List<Ball> inningsBalls = ballRepository
                .findByMatch_MatchKeyAndCycleNumberAndInningsOrderBySeqAsc(
                        matchKey, cycle, innings);

        List<Ball> overBalls = inningsBalls.stream()
                .filter(ball -> ball.getOverNumber().equals(over))
                .toList();

        long legalBallsInOver = overBalls.stream()
                .filter(ball -> Boolean.TRUE.equals(ball.getLegalDelivery()))
                .count();

        long inningsWickets = inningsBalls.stream()
                .filter(ball -> Boolean.TRUE.equals(ball.getWicket()))
                .count();

        boolean targetChased = false;
        if (innings == 2) {
            int firstInningsRuns = ballRepository
                    .findByMatch_MatchKeyAndCycleNumberAndInningsOrderBySeqAsc(
                            matchKey, cycle, 1)
                    .stream()
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0 : ball.getTotalRuns())
                    .sum();

            int secondInningsRuns = inningsBalls.stream()
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0 : ball.getTotalRuns())
                    .sum();

            targetChased = secondInningsRuns > firstInningsRuns;
        }

        // Score only after a completed over, an innings-ending 10th wicket, or a successful chase.
        if (legalBallsInOver < 6 && inningsWickets < 10 && !targetChased) {
            return;
        }

        int totalRuns = overBalls.stream()
                .mapToInt(ball -> ball.getTotalRuns() == null
                        ? 0 : ball.getTotalRuns())
                .sum();

        String actualBucket = getBucket(totalRuns);

        List<Prediction> predictions = predictionRepository
                .findByMatch_IdAndCycleNumberAndInningsAndOverAndScoredFalse(
                        latestBall.getMatch().getId(),
                        cycle,
                        innings,
                        over);

        for (Prediction prediction : predictions) {

            prediction.setActualBucket(actualBucket);
            prediction.setPoints(
                    calculatePoints(prediction.getBucket(), actualBucket));
            prediction.setScored(true);
        }

        predictionRepository.saveAll(predictions);
    }

    private String getBucket(int runs) {
        if (runs <= 5) {
            return "0-5";
        }

        if (runs <= 10) {
            return "6-10";
        }

        return "11+";
    }

    private int calculatePoints(String predicted, String actual) {

        if (predicted.equals(actual)) {
            return 10;
        }

        int predictedIndex = getBucketIndex(predicted);
        int actualIndex = getBucketIndex(actual);

        return Math.abs(predictedIndex - actualIndex) == 1 ? 3 : 0;
    }

    private int getBucketIndex(String bucket) {
        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> -1;
        };
    }
}

