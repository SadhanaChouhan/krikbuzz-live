package com.krikbuzz.backend.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.LeaderboardEntryResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.service.interfaces.LeaderboardService;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LeaderboardServiceImpl implements LeaderboardService {

    private final PredictionRepository predictionRepository;
    private final BallRepository ballRepository;
    private final MatchService matchService;

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getLeaderboard(String matchKey) {

        Match match = matchService.getMatchByKey(matchKey);

        int cycleNumber = ballRepository
                .findTopByMatch_MatchKeyOrderBySeqDesc(matchKey)
                .map(Ball::getCycleNumber)
                .orElse(1);

        List<Prediction> predictions =
                predictionRepository
                        .findByMatch_IdAndCycleNumberOrderByPointsDesc(
                                match.getId(), cycleNumber);

        Map<Long, FanScore> scores = new HashMap<>();

        for (Prediction prediction : predictions) {

            Long userId = prediction.getUser().getId();

            FanScore score = scores.computeIfAbsent(
                    userId,
                    id -> new FanScore(
                            id,
                            prediction.getUser().getName()
                    )
            );

            score.totalPoints += prediction.getPoints() == null
                    ? 0 : prediction.getPoints();

            if (Boolean.TRUE.equals(prediction.getScored())
                    && prediction.getBucket().equals(prediction.getActualBucket())) {
                score.correctPredictions++;
            }
        }

        List<FanScore> sortedScores = new ArrayList<>(scores.values());

        sortedScores.sort(
                Comparator.comparingInt((FanScore score) -> score.totalPoints)
                        .reversed()
                        .thenComparing(score -> score.name,
                                String.CASE_INSENSITIVE_ORDER)
        );

        List<LeaderboardEntryResponse> leaderboard = new ArrayList<>();

        int rank = 0;
        int previousPoints = Integer.MIN_VALUE;

        for (int i = 0; i < sortedScores.size(); i++) {

            FanScore score = sortedScores.get(i);

            if (score.totalPoints != previousPoints) {
                rank = i + 1;
            }

            leaderboard.add(
                    new LeaderboardEntryResponse(
                            rank,
                            score.name,
                            score.totalPoints,
                            score.correctPredictions
                    )
            );

            previousPoints = score.totalPoints;
        }

        return leaderboard;
    }

    private static class FanScore {

        private final Long userId;
        private final String name;
        private int totalPoints;
        private int correctPredictions;

        private FanScore(Long userId, String name) {
            this.userId = userId;
            this.name = name;
        }
    }
}
