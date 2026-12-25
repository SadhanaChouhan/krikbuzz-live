package com.krikbuzz.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.krikbuzz.backend.dto.request.AskMatchRequest;
import com.krikbuzz.backend.dto.response.AskMatchResponse;
import com.krikbuzz.backend.service.AskMatchService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class AskMatchController {

    private final AskMatchService askMatchService;

    @PostMapping("/{id}/ask")
    public ResponseEntity<AskMatchResponse> askMatch(
            @PathVariable("id") String matchKey,
            @Valid @RequestBody AskMatchRequest request) {

        AskMatchResponse response = askMatchService.askMatch(
                matchKey,
                request.getQuestion().trim());

        return ResponseEntity.ok(response);
    }
}
