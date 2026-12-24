package com.krikbuzz.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BallResponse {

    private Integer seq;
    private Integer cycleNumber;
    private Integer innings;
    private Integer overNumber;
    private Integer ballNumber;
    private Integer runs;
    private Integer totalRuns;
    private Boolean wicket;
    private Boolean legalDelivery;
    private String commentary;
}
