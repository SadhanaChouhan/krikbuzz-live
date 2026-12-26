package com.krikbuzz.backend.service.interfaces;

import com.krikbuzz.backend.dto.response.BallResponse;

public interface BallSimulatorService {

    void simulateDemoBall();

    BallResponse simulateBallForMatch(String matchKey);
}
