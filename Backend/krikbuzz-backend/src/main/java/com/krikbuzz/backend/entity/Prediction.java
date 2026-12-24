package com.krikbuzz.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "predictions",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_prediction_user_over",
            columnNames = {
                "user_id",
                "match_id",
                "cycle_number",
                "innings",
                "over_number"
            }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "cycle_number", nullable = false)
    private Integer cycleNumber;

    @Column(nullable = false)
    private Integer innings;

    @Column(name = "over_number", nullable = false)
    private Integer over;

    @Column(nullable = false, length = 5)
    private String bucket;

    @Column(name = "actual_bucket", length = 5)
    private String actualBucket;

    @Column(nullable = false)
    private Integer points = 0;

    @Column(nullable = false)
    private Boolean scored = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (points == null) points = 0;
        if (scored == null) scored = false;
    }
}
