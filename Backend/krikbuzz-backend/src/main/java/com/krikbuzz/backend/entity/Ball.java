package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "balls", uniqueConstraints = {
        @UniqueConstraint(name = "uk_match_sequence", columnNames = { "match_id", "seq" })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(nullable = false)
    private Integer seq;

    private Integer innings;

    private Integer overNumber;

    private Integer ballNumber;

    private Integer runs;

    private Integer totalRuns;

    private Boolean wicket;

    private Boolean legalDelivery;

    private String batter;

    private String bowler;

    private String commentary;

    @Column(nullable = false)
    private Integer cycleNumber;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (cycleNumber == null) {
            cycleNumber = 1;
        }
    }
}
