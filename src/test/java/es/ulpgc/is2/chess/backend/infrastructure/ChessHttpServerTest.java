package es.ulpgc.is2.chess.backend.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
import es.ulpgc.is2.chess.backend.infrastructure.persistence.InMemoryRoomRepository;
import es.ulpgc.is2.chess.backend.infrastructure.web.ChessHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class ChessHttpServerTest {

    private ChessHttpServer server;
    private HttpClient client;
    private ObjectMapper mapper;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        ChessRoomService service = new ChessRoomService(new InMemoryRoomRepository());
        server = new ChessHttpServer(service, service, service);
        int port = server.start(0); // Puerto efímero libre para evitar colisiones
        baseUrl = "http://localhost:" + port;
        client = HttpClient.newHttpClient();
        mapper = new ObjectMapper();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void shouldSupportFullRoomLifecycleOverHttp() throws Exception {
        // 1. Crear sala
        HttpResponse<String> createRes = postJson("/api/rooms", "{\"username\":\"Ana\"}");
        assertEquals(201, createRes.statusCode());
        JsonNode hostSession = mapper.readTree(createRes.body());
        String roomId = hostSession.get("room").get("roomId").asText();
        String inviteCode = hostSession.get("room").get("inviteCode").asText();
        String whitePlayerId = hostSession.get("playerId").asText();

        // 2. Unirse por código de invitación
        HttpResponse<String> joinRes = postJson("/api/rooms/join",
                "{\"inviteCode\":\"" + inviteCode + "\",\"username\":\"Luis\"}");
        assertEquals(200, joinRes.statusCode());
        JsonNode guestSession = mapper.readTree(joinRes.body());
        assertEquals("IN_PROGRESS", guestSession.get("room").get("status").asText());

        // 3. Realizar jugada válida
        HttpResponse<String> moveRes = postJson("/api/rooms/" + roomId + "/moves",
                "{\"playerId\":\"" + whitePlayerId + "\",\"from\":\"e2\",\"to\":\"e4\"}");
        assertEquals(200, moveRes.statusCode());
        JsonNode updatedRoom = mapper.readTree(moveRes.body());
        assertEquals("BLACK", updatedRoom.get("currentTurn").asText());
        assertEquals(1, updatedRoom.get("moves").size());

        // 4. Intentar jugada ilegal (turno incorrecto) devuelve 400 Bad Request
        HttpResponse<String> invalidMoveRes = postJson("/api/rooms/" + roomId + "/moves",
                "{\"playerId\":\"" + whitePlayerId + "\",\"from\":\"d2\",\"to\":\"d4\"}");
        assertEquals(400, invalidMoveRes.statusCode());
        assertTrue(invalidMoveRes.body().contains("error"));
    }

    private HttpResponse<String> postJson(String path, String jsonBody) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void shouldReportErrorsWithMeaningfulStatusCodes() throws Exception {
        assertEquals(400, postJson("/api/rooms", "{not json").statusCode());
        assertEquals(400, postJson("/api/rooms", "null").statusCode());
        assertEquals(400, postJson("/api/rooms", "{}").statusCode());
        assertEquals(404, postJson("/api/rooms/join", "{\"inviteCode\":\"ZZZZZZ\",\"username\":\"Luis\"}").statusCode());
        assertEquals(404, get("/api/rooms/unknown").statusCode());
        assertEquals(404, get("/api/rooms/unknown/history").statusCode());
        assertEquals(404, get("/api/rooms/unknown/other").statusCode());
        assertEquals(405, get("/api/rooms/unknown/moves").statusCode());
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
