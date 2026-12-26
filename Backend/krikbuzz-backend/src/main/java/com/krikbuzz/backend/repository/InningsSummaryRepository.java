package com.krikbuzz.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.InningsSummary;

public interface InningsSummaryRepository extends JpaRepository<InningsSummary, Long> {

    Optional<InningsSummary> findByMatch_IdAndCycleNumberAndInnings(
            Long matchId,
            Integer cycleNumber,
            Integer innings);

    List<InningsSummary> findByMatch_MatchKeyAndCycleNumberOrderByInningsAsc(
            String matchKey,
            Integer cycleNumber);
}
