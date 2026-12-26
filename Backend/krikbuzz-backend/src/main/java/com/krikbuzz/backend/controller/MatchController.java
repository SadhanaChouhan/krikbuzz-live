package com.krikbuzz.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.BallsResponse;
import com.krikbuzz.backend.dto.response.InningsSummaryResponse;
import com.krikbuzz.backend.dto.response.MatchResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;
import com.krikbuzz.backend.service.InningsSummaryService;
import com.krikbuzz.backend.service.interfaces.BallSimulatorService;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final BallSimulatorService ballSimulatorService;
    private final InningsSummaryService inningsSummaryService;

    @GetMapping
    public List<MatchResponse> getAllMatches() {

        return matchService.getAllMatches()
                .stream()
                .map(this::mapToMatchResponse)
                .toList();
    }

    @GetMapping("/{matchKey}/balls")
    public BallsResponse getBalls(
            @PathVariable String matchKey,
            @RequestParam(defaultValue = "0") Integer since) {

        List<BallResponse> balls = matchService
                .getBallsAfterSequence(matchKey, since)
                .stream()
                .map(this::mapToBallResponse)
                .toList();

        return new BallsResponse(balls);
    }

    @GetMapping("/{matchKey}/scoreboard")
    public ScoreboardResponse getScoreboard(
            @PathVariable String matchKey) {

        return matchService.getCurrentScoreboard(matchKey);
    }

    @PostMapping("/{matchKey}/simulate")
    public ResponseEntity<BallResponse> simulateBall(
            @PathVariable String matchKey) {

        BallResponse ball = ballSimulatorService.simulateBallForMatch(matchKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(ball);
    }

    @GetMapping("/{matchKey}/summaries")
    public List<InningsSummaryResponse> getInningsSummaries(
            @PathVariable String matchKey) {

        return inningsSummaryService.getSummariesForCurrentCycle(matchKey);
    }

    private MatchResponse mapToMatchResponse(Match match) {

        return new MatchResponse(
                match.getMatchKey(),
                match.getTeamA(),
                match.getTeamB(),
                match.getStatus(),
                match.getTotalOvers());
    }

    private BallResponse mapToBallResponse(Ball ball) {

        return new BallResponse(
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
    }
}
