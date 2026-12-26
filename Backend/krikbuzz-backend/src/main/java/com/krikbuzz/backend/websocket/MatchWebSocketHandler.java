package com.krikbuzz.backend.websocket;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import com.krikbuzz.backend.dto.response.BallResponse;
import com.krikbuzz.backend.dto.response.ChatMessageResponse;
import com.krikbuzz.backend.dto.response.InningsSummaryResponse;
import com.krikbuzz.backend.dto.response.ScoreboardResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.service.interfaces.MatchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final MatchService matchService;
    private final ObjectMapper objectMapper;

    private final Map<String, Set<ClientSession>> matchSessions = new ConcurrentHashMap<>();
    private final Map<String, ClientSession> sessionsById = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String matchKey = extractQueryParam(session.getUri(), "matchId", "demo");
        int since = parseSince(extractQueryParam(session.getUri(), "since", "0"));

        ClientSession client = new ClientSession(session, matchKey);
        sessionsById.put(session.getId(), client);

        synchronized (client.lock) {
            matchSessions
                    .computeIfAbsent(matchKey, key -> ConcurrentHashMap.newKeySet())
                    .add(client);

            try {
                List<Ball> missedBalls = matchService.getBallsAfterSequence(matchKey, since);
                for (Ball ball : missedBalls) {
                    BallResponse response = new BallResponse(
                            ball.getSeq(),
                            ball.getCycleNumber(),
                            ball.getInnings(),
                            ball.getOverNumber(),
                            ball.getBallNumber(),
                            ball.getRuns(),
                            ball.getTotalRuns(),
                            ball.getWicket(),
                            ball.getLegalDelivery(),
                            ball.getBatter(),
                            ball.getBowler(),
                            ball.getCommentary());
                    sendBallLocked(client, response);
                }

                ScoreboardResponse scoreboard = matchService.getCurrentScoreboard(matchKey);
                sendPayloadLocked(client, wrapWithType("scoreboard", scoreboard));
            } catch (Exception ex) {
                log.warn("Failed initial WebSocket replay for match={}, since={}: {}",
                        matchKey, since, ex.getMessage());
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        removeSession(session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        removeSession(session.getId());
    }

    public void broadcastBall(String matchKey, BallResponse ball) {
        Set<ClientSession> clients = matchSessions.get(matchKey);
        if (clients == null || clients.isEmpty()) {
            return;
        }

        for (ClientSession client : clients) {
            synchronized (client.lock) {
                sendBallLocked(client, ball);
            }
        }
    }

    public void broadcastCommentaryUpdate(String matchKey, Integer seq, String commentary) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "commentary");
        payload.put("matchKey", matchKey);
        payload.put("seq", seq);
        payload.put("commentary", commentary);
        broadcast(matchKey, payload);
    }

    public void broadcastScoreboard(String matchKey, ScoreboardResponse scoreboard) {
        broadcast(matchKey, wrapWithType("scoreboard", scoreboard));
    }

    public void broadcastChat(String matchKey, ChatMessageResponse chatMessage) {
        broadcast(matchKey, wrapWithType("chat", chatMessage));
    }

    public void broadcastInningsSummary(String matchKey, InningsSummaryResponse summary) {
        broadcast(matchKey, summary);
    }

    private void broadcast(String matchKey, Object payload) {
        Set<ClientSession> clients = matchSessions.get(matchKey);
        if (clients == null || clients.isEmpty()) {
            return;
        }

        for (ClientSession client : clients) {
            synchronized (client.lock) {
                sendPayloadLocked(client, payload);
            }
        }
    }

    private void sendBallLocked(ClientSession client, BallResponse ball) {
        if (ball.getSeq() == null || ball.getSeq() <= client.lastSentSeq) {
            return;
        }
        if (sendPayloadLocked(client, ball)) {
            client.lastSentSeq = ball.getSeq();
        }
    }

    private boolean sendPayloadLocked(ClientSession client, Object payload) {
        if (!client.session.isOpen()) {
            removeSession(client.session.getId());
            return false;
        }

        try {
            String json = objectMapper.writeValueAsString(payload);
            client.session.sendMessage(new TextMessage(json));
            return true;
        } catch (IOException ex) {
            log.debug("Closing unreachable WebSocket session {}: {}",
                    client.session.getId(), ex.getMessage());
            removeSession(client.session.getId());
            return false;
        }
    }

    private void removeSession(String sessionId) {
        ClientSession removed = sessionsById.remove(sessionId);
        if (removed != null) {
            Set<ClientSession> clients = matchSessions.get(removed.matchKey);
            if (clients != null) {
                clients.remove(removed);
            }
        }
    }

    private Map<String, Object> wrapWithType(String type, Object data) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        map.put("data", data);
        return map;
    }

    private String extractQueryParam(URI uri, String name, String defaultValue) {
        if (uri == null) {
            return defaultValue;
        }
        String value = UriComponentsBuilder.fromUri(uri)
                .build()
                .getQueryParams()
                .getFirst(name);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    private int parseSince(String raw) {
        try {
            int parsed = Integer.parseInt(raw);
            return Math.max(0, parsed);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static class ClientSession {
        private final WebSocketSession session;
        private final String matchKey;
        private final Object lock = new Object();
        private int lastSentSeq = 0;

        private ClientSession(WebSocketSession session, String matchKey) {
            this.session = session;
            this.matchKey = matchKey;
        }
    }
}
