package com.krikbuzz.backend.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.InningsSummaryResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.InningsSummary;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.InningsSummaryRepository;
import com.krikbuzz.backend.service.interfaces.LiveUpdateService;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class InningsSummaryService {

    private final BallRepository ballRepository;
    private final InningsSummaryRepository summaryRepository;
    private final MatchService matchService;
    private final AiService aiService;
    private final LiveUpdateService liveUpdateService;

    @Async("aiTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateIfInningsEnded(String matchKey, Integer seq) {
        try {
            Ball latestBall = ballRepository
                    .findByMatch_MatchKeyAndSeq(matchKey, seq)
                    .orElse(null);

            if (latestBall == null) {
                return;
            }

            Match match = matchService.getMatchByKey(matchKey);
            int cycle = latestBall.getCycleNumber() == null ? 1 : latestBall.getCycleNumber();
            int innings = latestBall.getInnings();

            if (summaryRepository.findByMatch_IdAndCycleNumberAndInnings(
                    match.getId(), cycle, innings).isPresent()) {
                return;
            }

            List<Ball> inningsBalls = ballRepository
                    .findByMatch_MatchKeyAndCycleNumberAndInningsOrderBySeqAsc(
                            matchKey, cycle, innings);

            int totalRuns = inningsBalls.stream()
                    .mapToInt(b -> b.getTotalRuns() != null ? b.getTotalRuns() : (b.getRuns() != null ? b.getRuns() : 0))
                    .sum();
            int wickets = (int) inningsBalls.stream()
                    .filter(b -> Boolean.TRUE.equals(b.getWicket()))
                    .count();
            int legalBalls = (int) inningsBalls.stream()
                    .filter(b -> Boolean.TRUE.equals(b.getLegalDelivery()))
                    .count();

            boolean oversDone = legalBalls >= match.getTotalOvers() * 6;
            boolean allOut = wickets >= 10;
            boolean targetChased = false;

            if (innings == 2) {
                int firstInningsRuns = ballRepository
                        .findByMatch_MatchKeyAndCycleNumberAndInningsOrderBySeqAsc(matchKey, cycle, 1)
                        .stream()
                        .mapToInt(b -> b.getTotalRuns() != null ? b.getTotalRuns() : (b.getRuns() != null ? b.getRuns() : 0))
                        .sum();
                targetChased = totalRuns > firstInningsRuns;
            }

            if (!oversDone && !allOut && !targetChased) {
                return;
            }

            String overs = (legalBalls / 6) + "." + (legalBalls % 6);
            String battingTeam = innings == 1 ? match.getTeamA() : match.getTeamB();
            long fours = inningsBalls.stream().filter(b -> Integer.valueOf(4).equals(b.getRuns())).count();
            long sixes = inningsBalls.stream().filter(b -> Integer.valueOf(6).equals(b.getRuns())).count();
            double runRate = legalBalls == 0 ? 0.0 : Math.round(((totalRuns * 6.0) / legalBalls) * 100.0) / 100.0;

            Map<String, Integer> batterRuns = new HashMap<>();
            Map<String, Integer> bowlerWickets = new HashMap<>();
            for (Ball b : inningsBalls) {
                if (b.getBatter() != null) {
                    batterRuns.merge(b.getBatter(), b.getRuns() == null ? 0 : b.getRuns(), Integer::sum);
                }
                if (b.getBowler() != null && Boolean.TRUE.equals(b.getWicket())) {
                    bowlerWickets.merge(b.getBowler(), 1, Integer::sum);
                }
            }

            String topBatter = batterRuns.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey() + " (" + e.getValue() + " runs)")
                    .orElse("No individual batter data");

            String topBowler = bowlerWickets.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey() + " (" + e.getValue() + " wicket" + (e.getValue() == 1 ? "" : "s") + ")")
                    .orElse("No wickets recorded");

            Map<Integer, Integer> overTotals = new HashMap<>();
            for (Ball b : inningsBalls) {
                overTotals.merge(b.getOverNumber(), b.getTotalRuns() == null ? 0 : b.getTotalRuns(), Integer::sum);
            }
            String bestOver = overTotals.entrySet().stream()
                    .max(Comparator.comparingInt(Map.Entry::getValue))
                    .map(e -> "Over " + e.getKey() + " produced " + e.getValue() + " runs")
                    .orElse("Steady scoring throughout");

            String fallbackSummary = String.format(
                    "%s finished Innings %d on %d/%d in %s overs (run rate %.2f).",
                    battingTeam, innings, totalRuns, wickets, overs, runRate);
            String h1 = String.format("Boundary count: %d fours and %d sixes scored.", fours, sixes);
            String h2 = "Top batting contribution: " + topBatter + ".";
            String h3 = bestOver + "; leading bowler: " + topBowler + ".";

            String finalSummary = fallbackSummary;
            String finalH1 = h1;
            String finalH2 = h2;
            String finalH3 = h3;

            if (aiService.isAiEnabled()) {
                try {
                    String inningsData = String.format(
                            "Team: %s, Innings: %d, Total: %d/%d in %s overs, Run Rate: %.2f, "
                                    + "Fours: %d, Sixes: %d, Top Batter: %s, Top Bowler: %s, Biggest Over: %s",
                            battingTeam, innings, totalRuns, wickets, overs, runRate,
                            fours, sixes, topBatter, topBowler, bestOver);

                    String aiOutput = aiService.generateInningsSummary(inningsData);
                    for (String line : aiOutput.split("\\R")) {
                        String trimmed = line.trim();
                        if (trimmed.startsWith("SUMMARY:")) {
                            finalSummary = trimmed.substring("SUMMARY:".length()).trim();
                        } else if (trimmed.startsWith("H1:")) {
                            finalH1 = trimmed.substring("H1:".length()).trim();
                        } else if (trimmed.startsWith("H2:")) {
                            finalH2 = trimmed.substring("H2:".length()).trim();
                        } else if (trimmed.startsWith("H3:")) {
                            finalH3 = trimmed.substring("H3:".length()).trim();
                        }
                    }
                } catch (Exception ex) {
                    log.warn("AI innings summary fallback used for match={}, innings={}: {}",
                            matchKey, innings, ex.getMessage());
                }
            }

            InningsSummary entity = new InningsSummary();
            entity.setMatch(match);
            entity.setCycleNumber(cycle);
            entity.setInnings(innings);
            entity.setSummary(finalSummary);
            entity.setHighlight1(finalH1);
            entity.setHighlight2(finalH2);
            entity.setHighlight3(finalH3);
            entity.setTotalRuns(totalRuns);
            entity.setWickets(wickets);
            entity.setOvers(overs);

            InningsSummary saved = summaryRepository.save(entity);
            liveUpdateService.publishInningsSummary(matchKey, InningsSummaryResponse.from(saved));

        } catch (Exception ex) {
            log.warn("Failed to generate innings summary for match={}, seq={}: {}",
                    matchKey, seq, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<InningsSummaryResponse> getSummariesForCurrentCycle(String matchKey) {
        matchService.getMatchByKey(matchKey);

        int cycle = ballRepository
                .findTopByMatch_MatchKeyOrderBySeqDesc(matchKey)
                .map(Ball::getCycleNumber)
                .orElse(1);

        return summaryRepository
                .findByMatch_MatchKeyAndCycleNumberOrderByInningsAsc(matchKey, cycle)
                .stream()
                .map(InningsSummaryResponse::from)
                .toList();
    }
}
