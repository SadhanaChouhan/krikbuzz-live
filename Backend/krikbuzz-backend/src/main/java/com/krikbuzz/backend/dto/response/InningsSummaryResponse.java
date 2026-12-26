package com.krikbuzz.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.krikbuzz.backend.entity.InningsSummary;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class InningsSummaryResponse {

    private final String type = "innings_summary";
    private Long id;
    private String matchKey;
    private Integer cycleNumber;
    private Integer innings;
    private String summary;
    private List<String> highlights;
    private Integer totalRuns;
    private Integer wickets;
    private String overs;
    private LocalDateTime createdAt;

    public static InningsSummaryResponse from(InningsSummary entity) {
        return new InningsSummaryResponse(
                entity.getId(),
                entity.getMatch().getMatchKey(),
                entity.getCycleNumber(),
                entity.getInnings(),
                entity.getSummary(),
                List.of(
                        entity.getHighlight1(),
                        entity.getHighlight2(),
                        entity.getHighlight3()),
                entity.getTotalRuns(),
                entity.getWickets(),
                entity.getOvers(),
                entity.getCreatedAt());
    }
}
