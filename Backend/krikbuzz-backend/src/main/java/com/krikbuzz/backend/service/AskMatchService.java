package com.krikbuzz.backend.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.AskMatchResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AskMatchService {

    private static final String INSUFFICIENT_DATA_MESSAGE =
            "I don't have enough match data to answer that.";

    private final MatchService matchService;
    private final BallRepository ballRepository;
    private final AiService aiService;

    @Transactional(readOnly = true)
    public AskMatchResponse askMatch(String matchKey, String question) {

        Match match = matchService.getMatchByKey(matchKey);

        List<Ball> balls = ballRepository
                .findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        matchKey, 0);

        if (balls.isEmpty()) {
            return new AskMatchResponse(INSUFFICIENT_DATA_MESSAGE);
        }

        int currentCycle = balls.stream()
                .mapToInt(ball -> ball.getCycleNumber() == null
                        ? 1 : ball.getCycleNumber())
                .max()
                .orElse(1);

        List<Ball> currentBalls = balls.stream()
                .filter(ball -> (ball.getCycleNumber() == null
                        ? 1 : ball.getCycleNumber()) == currentCycle)
                .toList();

        MatchStats stats = computeStats(match, currentBalls);

        if (aiService.isAiEnabled()) {
            try {
                String matchData = buildMatchData(match, currentBalls, stats);
                String answer = aiService.askMatch(matchData, question);
                return new AskMatchResponse(answer);
            } catch (Exception ex) {
                log.warn("AI askMatch failed, using deterministic stored-data responder: {}",
                        ex.getMessage());
            }
        }

        return new AskMatchResponse(answerFromStoredData(question, match, stats));
    }

    private MatchStats computeStats(Match match, List<Ball> balls) {
        int currentInnings = balls.stream()
                .mapToInt(b -> b.getInnings() == null ? 1 : b.getInnings())
                .max()
                .orElse(1);

        List<Ball> inningsBalls = balls.stream()
                .filter(b -> Integer.valueOf(currentInnings).equals(b.getInnings()))
                .toList();

        int inningsRuns = inningsBalls.stream()
                .mapToInt(b -> b.getTotalRuns() != null ? b.getTotalRuns() : (b.getRuns() != null ? b.getRuns() : 0))
                .sum();
        int inningsWickets = (int) inningsBalls.stream()
                .filter(b -> Boolean.TRUE.equals(b.getWicket()))
                .count();
        int legalBalls = (int) inningsBalls.stream()
                .filter(b -> Boolean.TRUE.equals(b.getLegalDelivery()))
                .count();
        String overs = (legalBalls / 6) + "." + (legalBalls % 6);
        double runRate = legalBalls == 0
                ? 0.0
                : Math.round(((inningsRuns * 6.0) / legalBalls) * 100.0) / 100.0;

        long fours = balls.stream().filter(b -> Integer.valueOf(4).equals(b.getRuns())).count();
        long sixes = balls.stream().filter(b -> Integer.valueOf(6).equals(b.getRuns())).count();
        long totalWickets = balls.stream().filter(b -> Boolean.TRUE.equals(b.getWicket())).count();

        Map<String, Integer> batterRuns = new HashMap<>();
        Map<String, Integer> bowlerWickets = new HashMap<>();
        for (Ball b : balls) {
            if (b.getBatter() != null && !b.getBatter().isBlank()) {
                batterRuns.merge(b.getBatter(), b.getRuns() == null ? 0 : b.getRuns(), Integer::sum);
            }
            if (b.getBowler() != null && !b.getBowler().isBlank() && Boolean.TRUE.equals(b.getWicket())) {
                bowlerWickets.merge(b.getBowler(), 1, Integer::sum);
            }
        }

        return new MatchStats(
                currentInnings,
                currentInnings == 1 ? match.getTeamA() : match.getTeamB(),
                inningsRuns,
                inningsWickets,
                overs,
                runRate,
                fours,
                sixes,
                totalWickets,
                batterRuns,
                bowlerWickets);
    }

    private String buildMatchData(Match match, List<Ball> balls, MatchStats stats) {
        String batterSummary = stats.batterRuns.isEmpty()
                ? "Not recorded"
                : stats.batterRuns.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .map(e -> e.getKey() + ": " + e.getValue() + " runs")
                        .collect(Collectors.joining(", "));

        String bowlerSummary = stats.bowlerWickets.isEmpty()
                ? "No wickets recorded with bowler names"
                : stats.bowlerWickets.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .map(e -> e.getKey() + ": " + e.getValue() + " wicket(s)")
                        .collect(Collectors.joining(", "));

        List<Ball> recent = balls.size() > 18 ? balls.subList(balls.size() - 18, balls.size()) : balls;
        String recentDeliveries = recent.stream()
                .map(ball -> String.format(
                        "Innings %s, Over %s.%s: Batter=%s, Bowler=%s, Runs=%s, Wicket=%s",
                        ball.getInnings(),
                        ball.getOverNumber(),
                        ball.getBallNumber(),
                        ball.getBatter() != null ? ball.getBatter() : "N/A",
                        ball.getBowler() != null ? ball.getBowler() : "N/A",
                        ball.getRuns(),
                        ball.getWicket()))
                .collect(Collectors.joining("\n"));

        return """
                Match: %s vs %s
                Status: %s
                Total Overs: %s
                Current Innings: %d (%s)
                Current Score: %d/%d in %s overs (Run Rate: %.2f)
                Match Fours: %d, Match Sixes: %d, Total Wickets: %d
                Batter Runs: %s
                Bowler Wickets: %s

                Recent Deliveries:
                %s
                """.formatted(
                match.getTeamA(),
                match.getTeamB(),
                match.getStatus(),
                match.getTotalOvers(),
                stats.currentInnings,
                stats.battingTeam,
                stats.inningsRuns,
                stats.inningsWickets,
                stats.overs,
                stats.runRate,
                stats.fours,
                stats.sixes,
                stats.totalWickets,
                batterSummary,
                bowlerSummary,
                recentDeliveries);
    }

    private String answerFromStoredData(String question, Match match, MatchStats stats) {
        String q = question.toLowerCase(Locale.ROOT);

        if (q.contains("top scorer") || q.contains("most runs") || q.contains("highest scorer") || q.contains("leading scorer")) {
            return stats.batterRuns.entrySet().stream()
                    .max(Comparator.comparingInt(Map.Entry::getValue))
                    .map(e -> String.format("The top scorer so far is %s with %d runs.", e.getKey(), e.getValue()))
                    .orElse(INSUFFICIENT_DATA_MESSAGE);
        }

        if (q.contains("top bowler") || q.contains("most wickets") || q.contains("leading wicket")) {
            return stats.bowlerWickets.entrySet().stream()
                    .max(Comparator.comparingInt(Map.Entry::getValue))
                    .map(e -> String.format("The leading wicket-taker so far is %s with %d wicket(s).", e.getKey(), e.getValue()))
                    .orElse(INSUFFICIENT_DATA_MESSAGE);
        }

        if (q.contains("score") || q.contains("runs") && !q.contains("top")) {
            return String.format("%s are currently %d/%d in %s overs (Innings %d, run rate %.2f).",
                    stats.battingTeam, stats.inningsRuns, stats.inningsWickets,
                    stats.overs, stats.currentInnings, stats.runRate);
        }

        if (q.contains("run rate") || q.contains("rpo")) {
            return String.format("The current run rate for %s is %.2f runs per over.",
                    stats.battingTeam, stats.runRate);
        }

        if (q.contains("wicket")) {
            return String.format("%d wicket(s) have fallen in Innings %d (%d total wicket(s) in this match cycle).",
                    stats.inningsWickets, stats.currentInnings, stats.totalWickets);
        }

        if (q.contains("six")) {
            return String.format("%d six(es) have been hit so far in this match cycle.", stats.sixes);
        }

        if (q.contains("four") || q.contains("boundar")) {
            return String.format("%d four(s) and %d six(es) have been hit so far in this match cycle.",
                    stats.fours, stats.sixes);
        }

        if (q.contains("over")) {
            return String.format("%s overs have been bowled in Innings %d out of %d overs.",
                    stats.overs, stats.currentInnings, match.getTotalOvers());
        }

        return INSUFFICIENT_DATA_MESSAGE;
    }

    private record MatchStats(
            int currentInnings,
            String battingTeam,
            int inningsRuns,
            int inningsWickets,
            String overs,
            double runRate,
            long fours,
            long sixes,
            long totalWickets,
            Map<String, Integer> batterRuns,
            Map<String, Integer> bowlerWickets) {
    }
}
