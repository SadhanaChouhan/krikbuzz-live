package com.krikbuzz.backend.dto.response;

import lombok.Getter;

@Getter
public class BallResponse {

    private final String type = "ball";
    private final Integer seq;
    private final Integer cycleNumber;
    private final Integer innings;
    private final Integer overNumber;
    private final Integer ballNumber;
    private final Integer runs;
    private final Integer totalRuns;
    private final Boolean wicket;
    private final Boolean legalDelivery;
    private final String batter;
    private final String bowler;
    private final String commentary;

    public BallResponse(
            Integer seq,
            Integer cycleNumber,
            Integer innings,
            Integer overNumber,
            Integer ballNumber,
            Integer runs,
            Integer totalRuns,
            Boolean wicket,
            Boolean legalDelivery,
            String commentary) {
        this(seq, cycleNumber, innings, overNumber, ballNumber,
                runs, totalRuns, wicket, legalDelivery, null, null, commentary);
    }

    public BallResponse(
            Integer seq,
            Integer cycleNumber,
            Integer innings,
            Integer overNumber,
            Integer ballNumber,
            Integer runs,
            Integer totalRuns,
            Boolean wicket,
            Boolean legalDelivery,
            String batter,
            String bowler,
            String commentary) {
        this.seq = seq;
        this.cycleNumber = cycleNumber;
        this.innings = innings;
        this.overNumber = overNumber;
        this.ballNumber = ballNumber;
        this.runs = runs;
        this.totalRuns = totalRuns;
        this.wicket = wicket;
        this.legalDelivery = legalDelivery;
        this.batter = batter;
        this.bowler = bowler;
        this.commentary = commentary;
    }
}
