package es.ulpgc.is2.chess.backend;

import es.ulpgc.is2.chess.backend.application.port.out.RoomRepository;
import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
import es.ulpgc.is2.chess.backend.infrastructure.persistence.JsonFileRoomRepository;
import es.ulpgc.is2.chess.backend.infrastructure.web.ChessHttpServer;

import java.io.IOException;
import java.nio.file.Path;

public class BackendApplication {
    public static final int DEFAULT_PORT = 8080;
    public static final Path DEFAULT_STORAGE_PATH = Path.of("data", "rooms.json");

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        Path storagePath = args.length > 1 ? Path.of(args[1]) : DEFAULT_STORAGE_PATH;

        RoomRepository repository = new JsonFileRoomRepository(storagePath);
        ChessRoomService chessService = new ChessRoomService(repository);
        ChessHttpServer httpServer = new ChessHttpServer(chessService, chessService, chessService);

        int boundPort = httpServer.start(port);
        System.out.println("Chess Backend HTTP Server running on http://localhost:" + boundPort);
        System.out.println("Persisting rooms at: " + storagePath.toAbsolutePath());

        Runtime.getRuntime().addShutdownHook(new Thread(httpServer::stop));
    }
}
