
package com.krikbuzz.backend.service.impl;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.event.BallCreatedEvent;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.interfaces.BallSimulatorService;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BallSimulatorServiceImpl implements BallSimulatorService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final MatchService matchService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Scheduled(fixedRate = 3000)
    @Transactional
    public void simulateDemoBall() {

        Match match = matchService.getMatchByKey("demo");

        List<Ball> allBalls = ballRepository
                .findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        "demo", 0);

        int cycleNumber = allBalls.stream()
                .mapToInt(ball -> ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber())
                .max()
                .orElse(1);

        final int currentCycle = cycleNumber;

        List<Ball> cycleBalls = allBalls.stream()
                .filter(ball -> (ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber()) == currentCycle)
                .toList();

        // Start next cycle after match completion
        if ("COMPLETED".equals(match.getStatus())) {
            cycleNumber++;
            match.setStatus("LIVE");
            matchRepository.save(match);
            cycleBalls = List.of();
        }

        int seq = allBalls.stream()
                .mapToInt(Ball::getSeq)
                .max()
                .orElse(0) + 1;

        int innings = 1;
        int overNumber = 1;
        int ballNumber = 1;

        if (!cycleBalls.isEmpty()) {

            Ball lastBall = cycleBalls.get(cycleBalls.size() - 1);

            // Calculate first innings total
            int firstInningsRuns = cycleBalls.stream()
                    .filter(ball -> ball.getInnings() == 1)
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0
                            : ball.getTotalRuns())
                    .sum();

            // Calculate second innings total
            int secondInningsRuns = cycleBalls.stream()
                    .filter(ball -> ball.getInnings() == 2)
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0
                            : ball.getTotalRuns())
                    .sum();

            // Check whether second innings has chased the target
            if (lastBall.getInnings() == 2
                    && secondInningsRuns > firstInningsRuns) {

                match.setStatus("COMPLETED");
                matchRepository.save(match);

                System.out.println(
                        "MATCH COMPLETED | Target chased | Cycle: " + cycleNumber);

                return;
            }

            innings = lastBall.getInnings();
            overNumber = lastBall.getOverNumber();
            ballNumber = lastBall.getBallNumber() + 1;

            if (ballNumber > 6) {
                ballNumber = 1;
                overNumber++;
            }

            if (overNumber > match.getTotalOvers()) {
                overNumber = 1;

                if (innings == 1) {
                    innings = 2;
                } else {
                    match.setStatus("COMPLETED");
                    matchRepository.save(match);
                    return;
                }
            }

            final int currentInnings = innings;

            long wickets = cycleBalls.stream()
                    .filter(ball -> ball.getInnings().equals(currentInnings)
                            && Boolean.TRUE.equals(ball.getWicket()))
                    .count();

            if (wickets >= 10) {
                if (innings == 1) {
                    innings = 2;
                    overNumber = 1;
                    ballNumber = 1;
                } else {
                    match.setStatus("COMPLETED");
                    matchRepository.save(match);
                    return;
                }
            }
        }

        int[] possibleRuns = { 0, 1, 2, 3, 4, 6 };

        int runs = possibleRuns[ThreadLocalRandom.current().nextInt(possibleRuns.length)];

        boolean wicket = ThreadLocalRandom.current().nextInt(18) == 0;

        if (wicket) {
            runs = 0;
        }

        String commentary = wicket
                ? "OUT! The batter is dismissed!"
                : runs == 0
                        ? "Dot ball! No runs scored."
                        : runs == 4
                                ? "FOUR! Beautiful boundary!"
                                : runs == 6
                                        ? "SIX! What a massive hit!"
                                        : runs + " run(s) scored.";

        Ball ball = Ball.builder()
                .match(match)
                .seq(seq)
                .cycleNumber(cycleNumber)
                .innings(innings)
                .overNumber(overNumber)
                .ballNumber(ballNumber)
                .runs(runs)
                .totalRuns(runs)
                .wicket(wicket)
                .legalDelivery(true)
                .commentary(commentary)
                .build();

        ballRepository.save(ball);

        BallResponse ballResponse = new BallResponse(
                ball.getSeq(),
                ball.getInnings(),
                ball.getOverNumber(),
                ball.getBallNumber(),
                ball.getRuns(),
                ball.getTotalRuns(),
                ball.getWicket(),
                ball.getLegalDelivery(),
                ball.getCommentary());

        eventPublisher.publishEvent(
                new BallCreatedEvent(
                        match.getMatchKey(),
                        ballResponse));

        System.out.println(
                "BALL GENERATED | Cycle: " + cycleNumber
                        + " | Innings: " + innings
                        + " | Over: " + overNumber
                        + " | Ball: " + ballNumber
                        + " | Seq: " + seq);
    }
}
