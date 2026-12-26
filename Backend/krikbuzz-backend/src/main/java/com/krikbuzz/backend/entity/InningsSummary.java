package com.krikbuzz.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "innings_summaries",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_summary_match_cycle_innings",
            columnNames = { "match_id", "cycle_number", "innings" }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class InningsSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "cycle_number", nullable = false)
    private Integer cycleNumber;

    @Column(nullable = false)
    private Integer innings;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(nullable = false, length = 300)
    private String highlight1;

    @Column(nullable = false, length = 300)
    private String highlight2;

    @Column(nullable = false, length = 300)
    private String highlight3;

    @Column(nullable = false)
    private Integer totalRuns;

    @Column(nullable = false)
    private Integer wickets;

    @Column(nullable = false, length = 20)
    private String overs;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
