package com.krikbuzz.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.backend.dto.response.LeaderboardEntryResponse;
import com.krikbuzz.backend.service.interfaces.LeaderboardService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/matches/{matchKey}/leaderboard")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping
    public ResponseEntity<List<LeaderboardEntryResponse>> getLeaderboard(
            @PathVariable String matchKey) {

        return ResponseEntity.ok(
                leaderboardService.getLeaderboard(matchKey)
        );
    }
}
