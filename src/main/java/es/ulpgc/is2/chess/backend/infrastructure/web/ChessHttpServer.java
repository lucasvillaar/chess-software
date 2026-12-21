package es.ulpgc.is2.chess.backend.infrastructure.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.ulpgc.is2.chess.backend.application.port.in.GameHistoryUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.GamePlayUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.RoomManagementUseCase;
import es.ulpgc.is2.chess.backend.application.service.RoomNotFoundException;
import es.ulpgc.is2.chess.backend.domain.DomainException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executors;

public class ChessHttpServer {
    private final RoomManagementUseCase roomManagement;
    private final GamePlayUseCase gamePlay;
    private final GameHistoryUseCase gameHistory;
    private final ObjectMapper objectMapper;
    private final List<Route> routes;
    private HttpServer server;

    public ChessHttpServer(RoomManagementUseCase roomManagement, GamePlayUseCase gamePlay,
                           GameHistoryUseCase gameHistory) {
        this.roomManagement = Objects.requireNonNull(roomManagement, "RoomManagementUseCase cannot be null");
        this.gamePlay = Objects.requireNonNull(gamePlay, "GamePlayUseCase cannot be null");
        this.gameHistory = Objects.requireNonNull(gameHistory, "GameHistoryUseCase cannot be null");
        this.objectMapper = new ObjectMapper();
        this.routes = defineRoutes();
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

    private List<Route> defineRoutes() {
        return List.of(
                Route.of("GET", "/api/rooms", 200, (exchange, id) -> roomManagement.listAllRooms()),
                Route.of("POST", "/api/rooms", 201, (exchange, id) ->
                        roomManagement.createRoom(readJson(exchange, CreateRoomRequest.class).username())),
                Route.of("POST", "/api/rooms/join", 200, (exchange, id) -> {
                    JoinRoomRequest request = readJson(exchange, JoinRoomRequest.class);
                    return roomManagement.joinRoomByCode(request.inviteCode(), request.username());
                }),
                Route.of("GET", "/api/rooms/{roomId}", 200, (exchange, id) -> gamePlay.getRoomState(id)),
                Route.of("GET", "/api/rooms/{roomId}/history", 200, (exchange, id) -> gameHistory.getHistory(id)),
                Route.of("POST", "/api/rooms/{roomId}/moves", 200, (exchange, id) -> {
                    MakeMoveRequest request = readJson(exchange, MakeMoveRequest.class);
                    return gamePlay.makeMove(id, request.playerId(), request.from(), request.to(), request.promotion());
                }),
                Route.of("POST", "/api/rooms/{roomId}/resign", 200, (exchange, id) ->
                        gamePlay.resign(id, readJson(exchange, ResignRequest.class).playerId()))
        );
    }

    private void handleRoomsEndpoint(HttpExchange exchange) throws IOException {
        try {
            dispatch(exchange, exchange.getRequestURI().getPath().replaceAll("/+$", ""));
        } catch (RoomNotFoundException e) {
            sendError(exchange, 404, e.getMessage());
        } catch (JsonProcessingException e) {
            sendError(exchange, 400, "Malformed JSON body");
        } catch (DomainException | IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            sendError(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void dispatch(HttpExchange exchange, String path) throws IOException {
        List<Route> candidates = routes.stream().filter(route -> route.matchesPath(path)).toList();
        if (candidates.isEmpty()) {
            sendError(exchange, 404, "Endpoint not found");
            return;
        }
        Optional<Route> route = candidates.stream()
                .filter(candidate -> candidate.matchesMethod(exchange.getRequestMethod()))
                .findFirst();
        if (route.isEmpty()) {
            sendError(exchange, 405, "Method not allowed");
            return;
        }
        sendJson(exchange, route.get().successStatus(), route.get().invoke(exchange, path));
    }

    private <T> T readJson(HttpExchange exchange, Class<T> type) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] body = is.readAllBytes();
            if (body.length == 0) {
                throw new IllegalArgumentException("Request body cannot be empty");
            }
            T request = objectMapper.readValue(body, type);
            if (request == null) {
                throw new IllegalArgumentException("Request body cannot be null");
            }
            return request;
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

    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        sendJson(exchange, statusCode, Map.of("error", message));
    }

    private record CreateRoomRequest(String username) {}
    private record JoinRoomRequest(String inviteCode, String username) {}
    private record MakeMoveRequest(String playerId, String from, String to, String promotion) {}
    private record ResignRequest(String playerId) {}
}
