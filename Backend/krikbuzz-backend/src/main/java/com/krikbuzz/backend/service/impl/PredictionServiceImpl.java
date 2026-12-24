
package com.krikbuzz.backend.service.impl;

import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.request.PredictionRequest;
import com.krikbuzz.backend.dto.response.PredictionResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.enums.Role;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.service.interfaces.MatchService;
import com.krikbuzz.backend.service.interfaces.PredictionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PredictionServiceImpl implements PredictionService {

    private static final Set<String> VALID_BUCKETS =
            Set.of("0-5", "6-10", "11+");

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;
    private final BallRepository ballRepository;
    private final MatchService matchService;

    @Override
    @Transactional
    public PredictionResponse submitPrediction(
            String matchKey,
            String userEmail,
            PredictionRequest request) {

        // Validate request
        if (request == null
                || request.getInnings() == null
                || request.getOver() == null
                || request.getBucket() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid prediction request");
        }

        if (request.getInnings() < 1 || request.getOver() < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid innings or over number");
        }

        if (!VALID_BUCKETS.contains(request.getBucket())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bucket must be 0-5, 6-10 or 11+");
        }

        // Find user
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"));

        if (user.getRole() != Role.FAN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only fans can submit predictions");
        }

        // Find match
        Match match = matchService.getMatchByKey(matchKey);

        if ("COMPLETED".equals(match.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Match is completed");
        }

        // Fetch all balls in sequence order
        List<Ball> allBalls =
                ballRepository.findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        matchKey, 0);

        // Identify the current match cycle
        int cycleNumber = allBalls.stream()
                .mapToInt(ball -> ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber())
                .max()
                .orElse(1);

        List<Ball> cycleBalls = allBalls.stream()
                .filter(ball -> (ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber()) == cycleNumber)
                .toList();

        // Default prediction target before the first ball
        int expectedInnings = 1;
        int expectedOver = 1;

        if (!cycleBalls.isEmpty()) {

            Ball lastBall = cycleBalls.get(cycleBalls.size() - 1);

            int currentInnings = lastBall.getInnings();
            int currentOver = lastBall.getOverNumber();

            // Count wickets in the current innings
            long wickets = cycleBalls.stream()
                    .filter(ball ->
                            ball.getInnings().equals(currentInnings)
                            && Boolean.TRUE.equals(ball.getWicket()))
                    .count();

            if (currentInnings == 2) {
                int firstInningsRuns = cycleBalls.stream()
                        .filter(ball -> ball.getInnings() == 1)
                        .mapToInt(ball -> ball.getTotalRuns() == null
                                ? 0 : ball.getTotalRuns())
                        .sum();

                int secondInningsRuns = cycleBalls.stream()
                        .filter(ball -> ball.getInnings() == 2)
                        .mapToInt(ball -> ball.getTotalRuns() == null
                                ? 0 : ball.getTotalRuns())
                        .sum();

                if (secondInningsRuns > firstInningsRuns) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Match is completed");
                }
            }

            // Determine the next upcoming over
            if (wickets >= 10) {

                if (currentInnings == 1) {
                    expectedInnings = 2;
                    expectedOver = 1;
                } else {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Match innings have finished");
                }

            } else if (currentOver >= match.getTotalOvers()) {

                if (currentInnings == 1) {
                    expectedInnings = 2;
                    expectedOver = 1;
                } else {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Match innings have finished");
                }

            } else {

                expectedInnings = currentInnings;
                expectedOver = currentOver + 1;
            }
        }

        // Only allow prediction for the next upcoming over
        if (!request.getInnings().equals(expectedInnings)
                || !request.getOver().equals(expectedOver)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is allowed only for the next upcoming over: innings "
                            + expectedInnings
                            + ", over "
                            + expectedOver);
        }

        // Prevent duplicate predictions
        boolean alreadyPredicted = predictionRepository
                .findByUser_IdAndMatch_IdAndCycleNumberAndInningsAndOver(
                        user.getId(),
                        match.getId(),
                        cycleNumber,
                        expectedInnings,
                        expectedOver)
                .isPresent();

        if (alreadyPredicted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted for this over");
        }

        // Create prediction
        Prediction prediction = new Prediction();

        prediction.setUser(user);
        prediction.setMatch(match);
        prediction.setCycleNumber(cycleNumber);
        prediction.setInnings(expectedInnings);
        prediction.setOver(expectedOver);
        prediction.setBucket(request.getBucket());

        try {
            prediction = predictionRepository.saveAndFlush(prediction);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted for this over");
        }

        // Return response
        return new PredictionResponse(
                prediction.getId(),
                match.getMatchKey(),
                prediction.getInnings(),
                prediction.getOver(),
                prediction.getBucket(),
                prediction.getPoints(),
                prediction.getScored());
    }
}
