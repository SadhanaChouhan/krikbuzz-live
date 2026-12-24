package com.krikbuzz.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Ball;

public interface BallRepository extends JpaRepository<Ball, Long> {

        List<Ball> findByMatch_MatchKeyAndSeqGreaterThanOrderBySeqAsc(
                        String matchKey,
                        Integer seq);

        Optional<Ball> findTopByMatch_MatchKeyOrderBySeqDesc(
                        String matchKey);

        List<Ball> findByMatch_MatchKeyAndInningsOrderBySeqAsc(
                        String matchKey,
                        Integer innings);

        long countByMatch_MatchKey(String matchKey);

        List<Ball> findByMatch_MatchKeyAndCycleNumberOrderBySeqAsc(
                        String matchKey,
                        Integer cycleNumber);

        List<Ball> findByMatch_MatchKeyAndCycleNumberAndInningsOrderBySeqAsc(
                        String matchKey,
                        Integer cycleNumber,
                        Integer innings);

        Optional<Ball> findByMatch_MatchKeyAndSeq(String matchKey, Integer seq);
}
