package com.krikbuzz.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Builder
public class ScoreboardResponse {

    private String matchKey;
    private Integer innings;
    private Integer runs;
    private Integer wickets;
    private Integer legalBalls;
    private String overs;
    private Double runRate;

}
