
package com.krikbuzz.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.krikbuzz.backend.dto.request.PredictionRequest;
import com.krikbuzz.backend.dto.response.PredictionResponse;
import com.krikbuzz.backend.service.interfaces.PredictionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/matches/{matchKey}/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;

    @PostMapping
    public ResponseEntity<PredictionResponse> submitPrediction(
            @PathVariable String matchKey,
            @Valid @RequestBody PredictionRequest request,
            Authentication authentication) {

        PredictionResponse response =
                predictionService.submitPrediction(
                        matchKey,
                        authentication.getName(),
                        request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}

