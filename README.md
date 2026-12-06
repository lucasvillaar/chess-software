# Chess Software — Ingeniería del Software II (ULPGC)

Aplicación cliente-servidor de ajedrez multijugador por salas desarrollada en Java aplicando **Arquitectura Hexagonal (Puertos y Adaptadores)**, principios **SOLID** y desarrollo incremental respaldado por pruebas automatizadas.

---

## 1. Arquitectura del Sistema

El proyecto está estructurado siguiendo **Arquitectura Hexagonal** para aislar completamente la lógica de negocio del ajedrez de los detalles tecnológicos de transporte (HTTP/JSON), persistencia (ficheros en disco) e interfaz gráfica (Swing):

```text
es.ulpgc.is2.chess
└── backend
    ├── domain                         # Núcleo puro sin dependencias externas
    │   ├── Piece, PieceType, PieceColor
    │   ├── Position, Board (Iterable<Piece>), Move
    │   ├── MoveValidator              # Reglas estándar de movimiento y turnos
    │   ├── Game, GameStatus, User, Room
    │   └── DomainException
    ├── application                    # Casos de uso y contratos (Puertos)
    │   ├── dto                        # RoomStateDto, PlayerSessionDto, MoveDto
    │   ├── port.in                    # RoomManagementUseCase, GamePlayUseCase
    │   ├── port.out                   # RoomRepository
    │   └── service                    # ChessRoomService (Inversión de Dependencias)
    ├── infrastructure                 # Adaptadores primarios y secundarios
    │   ├── persistence                # InMemoryRoomRepository, JsonFileRoomRepository
    │   └── web                        # ChessHttpServer (com.sun.net.httpserver.HttpServer)
    └── BackendApplication             # Composition Root (ensamblaje e inyección)
```

### Decisiones de Diseño (SOLID y Hexagonal)

- **Aislamiento del Dominio:** el paquete `domain` no importa librerías de red, JSON ni interfaz gráfica. `Board` implementa `Iterable<Piece>` y `Position` encapsula coordenadas algebraicas (`e2`, `e4`) y matriciales.
- **Inversión y Segregación de Interfaces (DIP / ISP):** `ChessRoomService` implementa los puertos de entrada (`RoomManagementUseCase`, `GamePlayUseCase`) y depende exclusivamente de la interfaz `RoomRepository`, permitiendo intercambiar almacenamiento en memoria (`InMemoryRoomRepository`) por persistencia en disco (`JsonFileRoomRepository`) sin modificar los casos de uso.
- **Persistencia Segura en Disco:** `JsonFileRoomRepository` serializa el estado completo de las salas y partidas en formato JSON (`data/rooms.json`) utilizando `ReentrantReadWriteLock` y escritura atómica (`ATOMIC_MOVE`), garantizando la recuperación de partidas tras reiniciar el servidor.
- **API REST Ligera:** `ChessHttpServer` expone los casos de uso mediante `HttpServer` del JDK y hilos virtuales (`Executors.newVirtualThreadPerTaskExecutor()`).

---

## 2. API REST del Backend

| Método | Ruta | Descripción | Código HTTP |
|--------|------|-------------|-------------|
| GET | `/api/health` | Comprobación de estado del servidor | 200 OK |
| GET | `/api/rooms` | Lista todas las salas creadas | 200 OK |
| POST | `/api/rooms` | Crea una sala (`{"username": "Ana"}`) | 201 Created |
| POST | `/api/rooms/join` | Une al jugador invitado (`{"inviteCode": "...", "username": "Luis"}`) | 200 OK |
| GET | `/api/rooms/{roomId}` | Obtiene el tablero, turno e historial de la sala | 200 OK |
| POST | `/api/rooms/{roomId}/moves` | Ejecuta un movimiento (`{"playerId": "...", "from": "e2", "to": "e4"}`) | 200 OK / 400 Bad Request |

---

## 3. Requisitos y Ejecución

- **JDK:** Oracle OpenJDK 27 (código compatible con Java 21+)
- **Gestor de construcción:** Apache Maven 3.9+

### Ejecutar la batería de pruebas

Desde la terminal de IntelliJ IDEA o en la raíz del proyecto:

```bash
mvn test
```

### Arrancar el servidor Backend

Ejecuta la clase principal `es.ulpgc.is2.chess.backend.BackendApplication` desde IntelliJ IDEA (puerto por defecto 8080, almacenamiento en `data/rooms.json`) o mediante Maven:

```bash
mvn compile exec:java -Dexec.mainClass="es.ulpgc.is2.chess.backend.BackendApplication"
```

---

