package com.krikbuzz.backend.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.backend.dto.response.AskMatchResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.service.impl.MatchServiceImpl;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AskMatchService {

    private final MatchServiceImpl matchService;
    private final BallRepository ballRepository;
    private final AiService aiService;

    @Transactional(readOnly = true)
    public AskMatchResponse askMatch(String matchKey, String question) {

        Match match = matchService.getMatchByKey(matchKey);

        List<Ball> balls = ballRepository
                .findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        matchKey, 0);

        if (balls.isEmpty()) {
            return new AskMatchResponse(
                    "There is not enough match data to answer this question yet.");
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

        String matchData = buildMatchData(match, currentBalls);

        String answer = aiService.askMatch(matchData, question);

        return new AskMatchResponse(answer);
    }

    private String buildMatchData(Match match, List<Ball> balls) {

        String deliveries = balls.stream()
                .map(ball -> String.format(
                        "Innings %s, Over %s, Ball %s: Runs=%s, Wicket=%s, Legal=%s",
                        ball.getInnings(),
                        ball.getOverNumber(),
                        ball.getBallNumber(),
                        ball.getRuns(),
                        ball.getWicket(),
                        ball.getLegalDelivery()))
                .collect(Collectors.joining("\n"));

        return """
                Match: %s vs %s
                Status: %s
                Total Overs: %s

                Stored Ball-by-Ball Data:
                %s
                """.formatted(
                match.getTeamA(),
                match.getTeamB(),
                match.getStatus(),
                match.getTotalOvers(),
                deliveries);
    }
}
