package com.krikbuzz.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PredictionResponse {

    private Long id;
    private String matchKey;
    private Integer innings;
    private Integer over;
    private String bucket;
    private Integer points;
    private Boolean scored;
}

