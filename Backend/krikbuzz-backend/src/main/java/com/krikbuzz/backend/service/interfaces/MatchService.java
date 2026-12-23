package com.krikbuzz.backend.service.interfaces;

import java.util.List;

import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.Match;

public interface MatchService {

    Match createDemoMatchIfNotExists();

    Match getMatchByKey(String matchKey);

    List<Ball> getBallsAfterSequence(String matchKey, Integer since);

    List<Match> getAllMatches();

    ScoreboardResponse getCurrentScoreboard(String matchKey);
}

