package com.krikbuzz.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Prediction;

public interface PredictionRepository
        extends JpaRepository<Prediction, Long> {

    Optional<Prediction> findByUser_IdAndMatch_IdAndInningsAndOver(
            Long userId,
            Long matchId,
            Integer innings,
            Integer over
    );

    List<Prediction> findByMatch_IdAndInningsAndOver(
            Long matchId,
            Integer innings,
            Integer over
    );

    List<Prediction> findByMatch_IdOrderByPointsDesc(
            Long matchId
    );

    List<Prediction> findByMatch_IdAndScoredFalse(
            Long matchId
    );

    List<Prediction> findByMatch_IdAndInningsAndOverAndScoredFalse(
            Long matchId,
            Integer innings,
            Integer over
    );

    List<Prediction> findByMatch_IdAndCycleNumberAndInningsAndOverAndScoredFalse(
        Long matchId,
        Integer cycleNumber,
        Integer innings,
        Integer over
    );

    Optional<Prediction> findByUser_IdAndMatch_IdAndCycleNumberAndInningsAndOver(
        Long userId,
        Long matchId,
        Integer cycleNumber,
        Integer innings,
        Integer over
    );

    List<Prediction> findByMatch_IdAndCycleNumberOrderByPointsDesc(
        Long matchId,
        Integer cycleNumber
    );
}
