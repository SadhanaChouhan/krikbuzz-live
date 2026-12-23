package com.krikbuzz.backend.dto.response;

import lombok.AllArgsConstructor;

import lombok.Getter;

@Getter
@AllArgsConstructor
public class MatchResponse {

    private String id;
    private String teamA;
    private String teamB;
    private String status;
    private Integer totalOvers;

}
