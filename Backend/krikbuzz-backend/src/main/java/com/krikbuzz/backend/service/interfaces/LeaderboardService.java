package com.krikbuzz.backend.service.interfaces;

import java.util.List;

import com.krikbuzz.backend.dto.response.LeaderboardEntryResponse;

public interface LeaderboardService {

    List<LeaderboardEntryResponse> getLeaderboard(String matchKey);
}