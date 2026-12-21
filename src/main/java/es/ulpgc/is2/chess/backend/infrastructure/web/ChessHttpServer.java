package es.ulpgc.is2.chess.backend.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.application.port.in.GameHistoryUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.GamePlayUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.RoomManagementUseCase;
import es.ulpgc.is2.chess.backend.domain.DomainException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;

public class ChessHttpServer {
    private final RoomManagementUseCase roomManagement;
    private final GamePlayUseCase gamePlay;
    private final GameHistoryUseCase gameHistory;
    private final ObjectMapper objectMapper;
    private HttpServer server;

    public ChessHttpServer(RoomManagementUseCase roomManagement, GamePlayUseCase gamePlay,
                           GameHistoryUseCase gameHistory) {
        this.roomManagement = Objects.requireNonNull(roomManagement, "RoomManagementUseCase cannot be null");
        this.gamePlay = Objects.requireNonNull(gamePlay, "GamePlayUseCase cannot be null");
        this.gameHistory = Objects.requireNonNull(gameHistory, "GameHistoryUseCase cannot be null");
        this.objectMapper = new ObjectMapper();
    }

    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/rooms", this::handleRoomsEndpoint);
        server.createContext("/api/health", exchange -> sendJson(exchange, 200, Map.of("status", "UP")));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleRoomsEndpoint(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            // Normalizar barra final si no es la raíz
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }

            if ("/api/rooms".equals(path)) {
                if ("GET".equalsIgnoreCase(method)) {
                    List<RoomStateDto> rooms = roomManagement.listAllRooms();
                    sendJson(exchange, 200, rooms);
                    return;
                }
                if ("POST".equalsIgnoreCase(method)) {
                    CreateRoomRequest req = readJson(exchange, CreateRoomRequest.class);
                    PlayerSessionDto session = roomManagement.createRoom(req.username());
                    sendJson(exchange, 201, session);
                    return;
                }
                sendMethodNotAllowed(exchange);
                return;
            }

            if ("/api/rooms/join".equals(path)) {
                if ("POST".equalsIgnoreCase(method)) {
                    JoinRoomRequest req = readJson(exchange, JoinRoomRequest.class);
                    PlayerSessionDto session = roomManagement.joinRoomByCode(req.inviteCode(), req.username());
                    sendJson(exchange, 200, session);
                    return;
                }
                sendMethodNotAllowed(exchange);
                return;
            }

            String prefix = "/api/rooms/";
            if (path.startsWith(prefix)) {
                String remainder = path.substring(prefix.length());
                String[] segments = remainder.split("/");

                if (segments.length == 1 && !segments[0].isBlank()) {
                    if ("GET".equalsIgnoreCase(method)) {
                        RoomStateDto room = gamePlay.getRoomState(segments[0]);
                        sendJson(exchange, 200, room);
                        return;
                    }
                    sendMethodNotAllowed(exchange);
                    return;
                }

                if (segments.length == 2 && "moves".equals(segments[1])) {
                    if ("POST".equalsIgnoreCase(method)) {
                        MakeMoveRequest req = readJson(exchange, MakeMoveRequest.class);
                        RoomStateDto updated = gamePlay.makeMove(segments[0], req.playerId(), req.from(), req.to(), req.promotion());
                        sendJson(exchange, 200, updated);
                        return;
                    }
                    sendMethodNotAllowed(exchange);
                    return;
                }

                if (segments.length == 2 && "history".equals(segments[1])) {
                    if ("GET".equalsIgnoreCase(method)) {
                        sendJson(exchange, 200, gameHistory.getHistory(segments[0]));
                        return;
                    }
                    sendMethodNotAllowed(exchange);
                    return;
                }

                if (segments.length == 2 && "resign".equals(segments[1])) {
                    if ("POST".equalsIgnoreCase(method)) {
                        ResignRequest req = readJson(exchange, ResignRequest.class);
                        sendJson(exchange, 200, gamePlay.resign(segments[0], req.playerId()));
                        return;
                    }
                    sendMethodNotAllowed(exchange);
                    return;
                }
            }

            sendJson(exchange, 404, Map.of("error", "Endpoint not found"));
        } catch (DomainException | IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, Map.of("error", "Internal server error: " + e.getMessage()));
        }
    }

    private <T> T readJson(HttpExchange exchange, Class<T> type) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] body = is.readAllBytes();
            if (body.length == 0) {
                throw new IllegalArgumentException("Request body cannot be empty");
            }
            return objectMapper.readValue(body, type);
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, Object payload) throws IOException {
        byte[] response = objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendJson(exchange, 405, Map.of("error", "Method not allowed"));
    }

    private record CreateRoomRequest(String username) {}
    private record JoinRoomRequest(String inviteCode, String username) {}
    private record ResignRequest(String playerId) {}
    private record MakeMoveRequest(String playerId, String from, String to, String promotion) {}
}