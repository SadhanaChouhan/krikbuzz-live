package com.krikbuzz.backend.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.service.interfaces.MatchService;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;

    @Transactional
    @Override
    public Match createDemoMatchIfNotExists() {

        return matchRepository.findByMatchKey("demo")
                .orElseGet(() -> {

                    Match match = Match.builder()
                            .matchKey("demo")
                            .teamA("India")
                            .teamB("Australia")
                            .status("LIVE")
                            .totalOvers(20)
                            .build();

                    return matchRepository.save(match);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Match getMatchByKey(String matchKey) {

        return matchRepository.findByMatchKey(matchKey)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Match not found: " + matchKey));

    }

    @Override
    @Transactional(readOnly = true)
    public List<Ball> getBallsAfterSequence(String matchKey, Integer since) {

        getMatchByKey(matchKey);
        return ballRepository.findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(matchKey, since);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public ScoreboardResponse getCurrentScoreboard(String matchKey) {

        Match match = getMatchByKey(matchKey);

        List<Ball> allBalls = ballRepository
                .findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        matchKey, 0);

        int currentCycle = allBalls.stream()
                .mapToInt(ball -> ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber())
                .max()
                .orElse(1);

        List<Ball> cycleBalls = allBalls.stream()
                .filter(ball -> (ball.getCycleNumber() == null
                        ? 1
                        : ball.getCycleNumber()) == currentCycle)
                .toList();

        int currentInnings = cycleBalls.stream()
                .mapToInt(ball -> ball.getInnings() == null
                        ? 1
                        : ball.getInnings())
                .max()
                .orElse(1);

        List<Ball> inningsBalls = cycleBalls.stream()
                .filter(ball -> ball.getInnings() != null
                        && ball.getInnings() == currentInnings)
                .toList();

        int totalRuns = inningsBalls.stream()
                .mapToInt(ball -> ball.getTotalRuns() != null
                        ? ball.getTotalRuns()
                        : (ball.getRuns() != null ? ball.getRuns() : 0))
                .sum();

        int wickets = (int) inningsBalls.stream()
                .filter(ball -> Boolean.TRUE.equals(ball.getWicket()))
                .count();

        int legalBalls = (int) inningsBalls.stream()
                .filter(ball -> Boolean.TRUE.equals(ball.getLegalDelivery()))
                .count();

        String overs = (legalBalls / 6) + "." + (legalBalls % 6);

        double runRate = legalBalls == 0
                ? 0.0
                : (totalRuns * 6.0) / legalBalls;

        return new ScoreboardResponse(
                match.getMatchKey(),
                currentInnings,
                totalRuns,
                wickets,
                legalBalls,
                overs,
                Math.round(runRate * 100.0) / 100.0);
    }

}
