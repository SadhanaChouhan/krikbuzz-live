package com.krikbuzz.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Match;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByMatchKey(String matchKey);

    boolean existsByMatchKey(String matchKey);

}
