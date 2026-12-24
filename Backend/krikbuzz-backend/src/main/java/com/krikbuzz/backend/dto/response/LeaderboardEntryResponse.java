package com.krikbuzz.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LeaderboardEntryResponse {

    private Integer rank;
    private String name;
    private Integer totalPoints;
    private Integer correctPredictions;
}
