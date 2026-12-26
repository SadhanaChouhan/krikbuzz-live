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

    private static final String[] TEAM_A_BATTERS = {
            "Rohit Sharma", "Yashasvi Jaiswal", "Virat Kohli", "Suryakumar Yadav",
            "Rishabh Pant", "Hardik Pandya", "Ravindra Jadeja", "Axar Patel",
            "Kuldeep Yadav", "Jasprit Bumrah", "Arshdeep Singh"
    };

    private static final String[] TEAM_B_BATTERS = {
            "Travis Head", "David Warner", "Mitchell Marsh", "Glenn Maxwell",
            "Marcus Stoinis", "Tim David", "Matthew Wade", "Pat Cummins",
            "Mitchell Starc", "Adam Zampa", "Josh Hazlewood"
    };

    private static final String[] TEAM_A_BOWLERS = {
            "Jasprit Bumrah", "Arshdeep Singh", "Hardik Pandya", "Kuldeep Yadav", "Axar Patel"
    };

    private static final String[] TEAM_B_BOWLERS = {
            "Mitchell Starc", "Josh Hazlewood", "Pat Cummins", "Adam Zampa", "Glenn Maxwell"
    };

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final MatchService matchService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Scheduled(fixedRate = 3000, initialDelay = 3000)
    @Transactional
    public void simulateDemoBall() {
        matchService.createDemoMatchIfNotExists();
        simulateBallForMatch("demo");
    }

    @Override
    @Transactional
    public BallResponse simulateBallForMatch(String matchKey) {

        Match match = matchService.getMatchByKey(matchKey);

        List<Ball> allBalls = ballRepository
                .findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        matchKey, 0);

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

        int firstInningsRuns = 0;
        int secondInningsRuns = 0;
        long currentInningsWicketsBeforeBall = 0;

        if (!cycleBalls.isEmpty()) {

            Ball lastBall = cycleBalls.get(cycleBalls.size() - 1);

            firstInningsRuns = cycleBalls.stream()
                    .filter(ball -> ball.getInnings() == 1)
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0
                            : ball.getTotalRuns())
                    .sum();

            secondInningsRuns = cycleBalls.stream()
                    .filter(ball -> ball.getInnings() == 2)
                    .mapToInt(ball -> ball.getTotalRuns() == null
                            ? 0
                            : ball.getTotalRuns())
                    .sum();

            // If previous cycle already chased target without status flip, start next cycle cleanly
            if (lastBall.getInnings() == 2 && secondInningsRuns > firstInningsRuns) {
                cycleNumber++;
                match.setStatus("LIVE");
                matchRepository.save(match);
                cycleBalls = List.of();
                firstInningsRuns = 0;
                secondInningsRuns = 0;
                innings = 1;
                overNumber = 1;
                ballNumber = 1;
            } else {
                innings = lastBall.getInnings();
                overNumber = lastBall.getOverNumber();
                ballNumber = Boolean.TRUE.equals(lastBall.getLegalDelivery())
                        ? lastBall.getBallNumber() + 1
                        : lastBall.getBallNumber();

                if (ballNumber > 6) {
                    ballNumber = 1;
                    overNumber++;
                }

                if (overNumber > match.getTotalOvers()) {
                    overNumber = 1;

                    if (innings == 1) {
                        innings = 2;
                    } else {
                        cycleNumber++;
                        match.setStatus("LIVE");
                        matchRepository.save(match);
                        cycleBalls = List.of();
                        firstInningsRuns = 0;
                        secondInningsRuns = 0;
                        innings = 1;
                        overNumber = 1;
                        ballNumber = 1;
                    }
                }

                if (!cycleBalls.isEmpty()) {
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
                            currentInningsWicketsBeforeBall = 0;
                        } else {
                            cycleNumber++;
                            match.setStatus("LIVE");
                            matchRepository.save(match);
                            cycleBalls = List.of();
                            firstInningsRuns = 0;
                            secondInningsRuns = 0;
                            innings = 1;
                            overNumber = 1;
                            ballNumber = 1;
                            currentInningsWicketsBeforeBall = 0;
                        }
                    } else {
                        currentInningsWicketsBeforeBall = wickets;
                    }
                }
            }
        }

        int[] possibleRuns = { 0, 1, 2, 3, 4, 6 };
        int runs = possibleRuns[ThreadLocalRandom.current().nextInt(possibleRuns.length)];
        boolean wicket = ThreadLocalRandom.current().nextInt(18) == 0;

        if (wicket) {
            runs = 0;
        }

        String[] batters = innings == 1 ? TEAM_A_BATTERS : TEAM_B_BATTERS;
        String[] bowlers = innings == 1 ? TEAM_B_BOWLERS : TEAM_A_BOWLERS;

        int strikerSlot = (int) Math.min(currentInningsWicketsBeforeBall + (ballNumber % 2), batters.length - 1);
        String batter = batters[strikerSlot];
        String bowler = bowlers[(overNumber - 1) % bowlers.length];

        String commentary = wicket
                ? String.format("OUT! %s dismisses %s!", bowler, batter)
                : runs == 0
                        ? String.format("Dot ball from %s to %s. No run.", bowler, batter)
                        : runs == 4
                                ? String.format("FOUR! %s drives %s to the boundary!", batter, bowler)
                                : runs == 6
                                        ? String.format("SIX! %s launches %s over the ropes!", batter, bowler)
                                        : String.format("%s takes %d run(s) off %s.", batter, runs, bowler);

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
                .batter(batter)
                .bowler(bowler)
                .commentary(commentary)
                .build();

        ballRepository.save(ball);

        // Immediately mark match completed if this delivery ends innings 2
        if (innings == 2) {
            int updatedSecondInningsRuns = secondInningsRuns + runs;
            long updatedWickets = currentInningsWicketsBeforeBall + (wicket ? 1 : 0);
            boolean oversCompleted = overNumber >= match.getTotalOvers() && ballNumber >= 6;

            if (updatedSecondInningsRuns > firstInningsRuns
                    || updatedWickets >= 10
                    || oversCompleted) {
                match.setStatus("COMPLETED");
                matchRepository.save(match);
            }
        }

        BallResponse ballResponse = new BallResponse(
                ball.getSeq(),
                ball.getCycleNumber(),
                ball.getInnings(),
                ball.getOverNumber(),
                ball.getBallNumber(),
                ball.getRuns(),
                ball.getTotalRuns(),
                ball.getWicket(),
                ball.getLegalDelivery(),
                ball.getBatter(),
                ball.getBowler(),
                ball.getCommentary());

        eventPublisher.publishEvent(
                new BallCreatedEvent(
                        match.getMatchKey(),
                        ballResponse));

        return ballResponse;
    }
}
