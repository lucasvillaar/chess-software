package es.ulpgc.is2.chess.frontend.infrastructure.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.ulpgc.is2.chess.frontend.application.model.ClientGameHistory;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerException;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HttpChessServerGateway implements ChessServerGateway {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final TypeReference<ClientPlayerSession> SESSION = new TypeReference<>() {};
    private static final TypeReference<ClientRoomState> ROOM = new TypeReference<>() {};
    private static final TypeReference<List<ClientRoomState>> ROOMS = new TypeReference<>() {};
    private static final TypeReference<ClientGameHistory> HISTORY = new TypeReference<>() {};

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpChessServerGateway(String baseUrl) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "Base URL cannot be null").replaceAll("/+$", "");
        this.httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public ClientPlayerSession createRoom(String username) {
        return post("/api/rooms", Map.of("username", username), SESSION);
    }

    @Override
    public ClientPlayerSession joinRoom(String inviteCode, String username) {
        return post("/api/rooms/join", Map.of("inviteCode", inviteCode, "username", username), SESSION);
    }

    @Override
    public ClientRoomState getRoomState(String roomId) {
        return get("/api/rooms/" + roomId, ROOM);
    }

    @Override
    public ClientRoomState sendMove(String roomId, String playerId, String from, String to, String promotion) {
        Map<String, String> payload = new HashMap<>(Map.of("playerId", playerId, "from", from, "to", to));
        if (promotion != null) {
            payload.put("promotion", promotion);
        }
        return post("/api/rooms/" + roomId + "/moves", payload, ROOM);
    }

    @Override
    public ClientRoomState resign(String roomId, String playerId) {
        return post("/api/rooms/" + roomId + "/resign", Map.of("playerId", playerId), ROOM);
    }

    @Override
    public List<ClientRoomState> listRooms() {
        return get("/api/rooms", ROOMS);
    }

    @Override
    public ClientGameHistory getHistory(String roomId) {
        return get("/api/rooms/" + roomId + "/history", HISTORY);
    }

    private <T> T get(String path, TypeReference<T> responseType) {
        return send(requestTo(path).GET().build(), responseType);
    }

    private <T> T post(String path, Map<String, String> body, TypeReference<T> responseType) {
        try {
            HttpRequest request = requestTo(path)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            return send(request, responseType);
        } catch (JsonProcessingException e) {
            throw new ChessServerException("Request could not be serialized", e);
        }
    }

    private HttpRequest.Builder requestTo(String path) {
        return HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(TIMEOUT);
    }

    private <T> T send(HttpRequest request, TypeReference<T> responseType) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new ChessServerException(errorMessageOf(response));
            }
            return objectMapper.readValue(response.body(), responseType);
        } catch (JsonProcessingException e) {
            throw new ChessServerException("Unexpected response from chess server", e);
        } catch (IOException e) {
            throw new ChessServerException("Cannot reach chess server at " + baseUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ChessServerException("Request interrupted", e);
        }
    }

    private String errorMessageOf(HttpResponse<String> response) {
        String fallback = "Server returned HTTP " + response.statusCode();
        try {
            return objectMapper.readTree(response.body()).path("error").asText(fallback);
        } catch (JsonProcessingException e) {
            return fallback;
        }
    }
}
