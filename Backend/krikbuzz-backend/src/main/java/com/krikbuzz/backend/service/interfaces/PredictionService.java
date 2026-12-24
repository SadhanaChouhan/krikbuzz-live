package com.krikbuzz.backend.service.interfaces;

import com.krikbuzz.backend.dto.request.PredictionRequest;
import com.krikbuzz.backend.dto.response.PredictionResponse;

public interface PredictionService {

    PredictionResponse submitPrediction(
            String matchKey,
            String userEmail,
            PredictionRequest request
    );
}

