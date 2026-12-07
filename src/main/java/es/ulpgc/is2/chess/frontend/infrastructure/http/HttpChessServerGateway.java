package es.ulpgc.is2.chess.frontend.infrastructure.http;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HttpChessServerGateway implements ChessServerGateway {
    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpChessServerGateway(String baseUrl) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "Base URL cannot be null").replaceAll("/+$", "");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public ClientPlayerSession createRoom(String username) {
        return post("/api/rooms", Map.of("username", username), ClientPlayerSession.class);
    }

    @Override
    public ClientPlayerSession joinRoom(String inviteCode, String username) {
        return post("/api/rooms/join", Map.of("inviteCode", inviteCode, "username", username), ClientPlayerSession.class);
    }

    @Override
    public ClientRoomState getRoomState(String roomId) {
        return get("/api/rooms/" + roomId, ClientRoomState.class);
    }

    @Override
    public ClientRoomState sendMove(String roomId, String playerId, String from, String to) {
        Map<String, String> payload = Map.of(
                "playerId", playerId,
                "from", from,
                "to", to
        );
        return post("/api/rooms/" + roomId + "/moves", payload, ClientRoomState.class);
    }

    @Override
    public List<ClientRoomState> listRooms() {
        return get("/api/rooms", new TypeReference<>() {});
    }

    private <T> T get(String path, Class<T> responseType) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ensureSuccess(response);
            return objectMapper.readValue(response.body(), responseType);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("Connection error with chess server: " + e.getMessage(), e);
        }
    }

    private <T> T get(String path, TypeReference<T> responseType) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ensureSuccess(response);
            return objectMapper.readValue(response.body(), responseType);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("Connection error with chess server: " + e.getMessage(), e);
        }
    }

    private <T> T post(String path, Object bodyObj, Class<T> responseType) {
        try {
            String json = objectMapper.writeValueAsString(bodyObj);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ensureSuccess(response);
            return objectMapper.readValue(response.body(), responseType);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("Connection error with chess server: " + e.getMessage(), e);
        }
    }

    private void ensureSuccess(HttpResponse<String> response) {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(response.body());
            if (root.has("error")) {
                throw new IllegalArgumentException(root.get("error").asText());
            }
        } catch (IOException ignored) {
        }
        throw new RuntimeException("Server returned HTTP " + response.statusCode());
    }
}