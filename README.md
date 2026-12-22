# Chess Software — Ingeniería del Software II (ULPGC)

Sistema de salas para jugar al ajedrez formado por dos aplicaciones Java independientes: un **frontend** de escritorio (Swing) y un **backend** HTTP/JSON con persistencia en disco. Ambas aplican **Arquitectura Hexagonal (Puertos y Adaptadores)**.

Un jugador crea una sala y recibe un código; otro se une con ese código o eligiéndola en la lista de salas. Los dos juegan sobre el mismo tablero, el backend valida las reglas y cada partida queda registrada para poder reproducirla jugada a jugada.

## Índice

1. [Requisitos y ejecución](#1-requisitos-y-ejecución)
2. [Capturas](#2-capturas)
3. [Arquitectura del sistema](#3-arquitectura-del-sistema)
4. [Arquitectura hexagonal del backend](#4-arquitectura-hexagonal-del-backend)
5. [Arquitectura hexagonal ligera del frontend](#5-arquitectura-hexagonal-ligera-del-frontend)
6. [Contrato de comunicación](#6-contrato-de-comunicación)
7. [Modelo de datos y persistencia](#7-modelo-de-datos-y-persistencia)
8. [Reglas de ajedrez validadas](#8-reglas-de-ajedrez-validadas)
9. [Idea propia: reproductor de partidas](#9-idea-propia-reproductor-de-partidas)
10. [Verificación](#10-verificación)
11. [Límites conocidos](#11-límites-conocidos)

---

## 1. Requisitos y ejecución

- **JDK 21 o superior**
- **Apache Maven 3.9+** (también sirve el que incluye IntelliJ IDEA)
- Dependencias, descargadas por Maven: `jackson-databind` 2.18.2 (JSON) y `junit-jupiter` 5.11.4 (pruebas)

No hace falta instalar ninguna base de datos.

### Compilar y ejecutar las pruebas

```bash
mvn test
```

### 1. Arrancar el backend

```bash
mvn compile exec:java -Dexec.mainClass="es.ulpgc.is2.chess.backend.BackendApplication"
```

### 2. Arrancar el frontend (una vez por jugador, en otra terminal)

```bash
mvn compile exec:java -Dexec.mainClass="es.ulpgc.is2.chess.frontend.FrontendApplication"
```

Desde IntelliJ IDEA basta con ejecutar `BackendApplication` y después `FrontendApplication` dos veces (activando *Allow multiple instances* en la configuración de ejecución).

### Configuración

| Aplicación | Argumento | Significado | Por defecto |
|------------|-----------|-------------|-------------|
| Backend | 1.º | Puerto HTTP | `8080` |
| Backend | 2.º | Fichero de datos | `data/rooms.json` |
| Frontend | 1.º | URL del backend | `http://localhost:8080` |

Por ejemplo, para usar el puerto 9090 se añade `-Dexec.args="9090 data/rooms.json"` al backend y `-Dexec.args="http://localhost:9090"` al frontend.

---

## 2. Capturas

### Creación de una sala
La sala recién creada muestra el código que hay que compartir.

![Sala creada](docs/images/room-created.png)

### Unión a una sala desde la lista
![Lista de salas](docs/images/lobby.png)

### Tablero durante una partida
La misma partida vista por las blancas y por las negras, con el tablero girado y la última jugada resaltada.

![Tablero de las blancas](docs/images/board-white.png)
![Tablero de las negras](docs/images/board-black.png)

### Partidas registradas y reproductor
![Partidas registradas](docs/images/room-list.png)
![Reproductor de partidas](docs/images/replay.png)

### Movimiento no válido
![Movimiento no válido](docs/images/invalid-move.png)

---

## 3. Arquitectura del sistema

```mermaid
flowchart LR
    A["Frontend A<br/>(Swing, blancas)"] -->|"HTTP + JSON"| B["Backend<br/>:8080"]
    C["Frontend B<br/>(Swing, negras)"] -->|"HTTP + JSON"| B
    B -->|"RoomRepository"| D[("data/rooms.json")]
```

| Parte | Responsabilidad |
|-------|-----------------|
| Frontend | Dibujar el tablero, recoger las acciones del jugador y pedir la pieza de promoción. No decide si una jugada es legal. |
| Backend | Coordinar salas y jugadores, validar las reglas, decidir el resultado y registrar las partidas. |
| `data/rooms.json` | Almacén. Solo accede a él el adaptador de persistencia del backend. |

El frontend consulta el estado de la sala cada 1,5 segundos (*polling*). Las dos aplicaciones no comparten clases: cada una tiene su propio modelo y solo las une el contrato HTTP.

---

## 4. Arquitectura hexagonal del backend

```mermaid
flowchart LR
    W["ChessHttpServer<br/>(adaptador de entrada)"] --> I["RoomManagementUseCase<br/>GamePlayUseCase<br/>GameHistoryUseCase"]
    I --> S["ChessRoomService"]
    S --> D["Dominio:<br/>Room, Game, Board, MoveValidator"]
    S --> O["RoomRepository<br/>(puerto de salida)"]
    J["JsonFileRoomRepository"] -.implementa.-> O
    M["InMemoryRoomRepository"] -.implementa.-> O
```

```text
es.ulpgc.is2.chess.backend
├── domain                  # Sin dependencias externas
│   ├── Room, User, Game, GameStatus, GameResult
│   ├── Board, Position, Piece, PieceType, PieceColor, Move
│   ├── MoveValidator       # Combina las reglas y protege al rey propio
│   ├── MoveRule            # BasicMovementRule, CastlingRule
│   └── AttackDetector      # Casillas atacadas y jaque
├── application
│   ├── port.in             # RoomManagementUseCase, GamePlayUseCase, GameHistoryUseCase
│   ├── port.out            # RoomRepository
│   ├── service             # ChessRoomService, RoomNotFoundException
│   └── dto                 # RoomStateDto, GameHistoryDto, PlayerSessionDto, MoveDto
├── infrastructure
│   ├── web                 # ChessHttpServer, Route
│   └── persistence         # JsonFileRoomRepository, InMemoryRoomRepository
└── BackendApplication      # Ensamblaje e inyección de dependencias
```

### Decisiones de diseño

- **Inversión de dependencias:** `ChessRoomService` solo conoce la interfaz `RoomRepository`. Las pruebas lo usan con `InMemoryRoomRepository` y la aplicación con `JsonFileRoomRepository`, sin cambiar el caso de uso.
- **Segregación de interfaces:** gestionar salas, jugar y consultar el histórico son tres puertos de entrada distintos.
- **Abierto/cerrado:** cada regla especial es una implementación de `MoveRule` y cada ruta HTTP es una entrada de una tabla de `Route`. Añadir una regla o una ruta no obliga a modificar las existentes.
- **Responsabilidad única:** `AttackDetector` sabe qué ataca cada pieza, las reglas saben cómo se mueve y `Game` decide turnos y resultado.
- **Patrones:** *Factory Method* (`Room.createWithHost`, `Move.of`, `Board.createInitialBoard`), *Iterator* (`Board` recorre sus casillas) y *Adapter* (HTTP y persistencia).

---

## 5. Arquitectura hexagonal ligera del frontend

```mermaid
flowchart LR
    U["ChessFrame, LobbyPanel, GamePanel,<br/>RoomListPanel, ReplayDialog<br/>(adaptador de entrada)"] --> I["PlayGameUseCase<br/>BrowseGamesUseCase"]
    I --> S["PlayGameService<br/>BrowseGamesService"]
    S --> O["ChessServerGateway<br/>(puerto de servicio)"]
    H["HttpChessServerGateway"] -.implementa.-> O
    F["FakeChessServerGateway<br/>(pruebas)"] -.implementa.-> O
```

```text
es.ulpgc.is2.chess.frontend
├── application
│   ├── model               # ClientRoomState, ClientPlayerSession, ClientMove, ClientGameHistory, GameReplay
│   ├── port.in             # PlayGameUseCase, BrowseGamesUseCase
│   ├── port.out            # ChessServerGateway, ChessServerException
│   └── service             # PlayGameService, BrowseGamesService
├── infrastructure
│   ├── http                # HttpChessServerGateway
│   └── ui                  # ChessFrame, LobbyPanel, RoomListPanel, GamePanel, ChessBoardPanel, ReplayDialog
└── FrontendApplication     # Ensamblaje
```

La interfaz gráfica nunca construye peticiones: solo llama a los casos de uso. `PlayGameService` guarda la sesión del jugador, valida los datos incompletos antes de usar la red y descarta las respuestas que llegan desordenadas.

---

## 6. Contrato de comunicación

Todos los cuerpos son JSON en UTF-8.

| Método | Ruta | Cuerpo | Respuesta |
|--------|------|--------|-----------|
| GET | `/api/health` | — | 200 `{"status":"UP"}` |
| GET | `/api/rooms` | — | 200 lista de `RoomState` |
| POST | `/api/rooms` | `{"username":"Ana"}` | 201 `PlayerSession` |
| POST | `/api/rooms/join` | `{"inviteCode":"ABC234","username":"Luis"}` | 200 `PlayerSession` |
| GET | `/api/rooms/{roomId}` | — | 200 `RoomState` |
| POST | `/api/rooms/{roomId}/moves` | `{"playerId":"...","from":"e2","to":"e4"}` | 200 `RoomState` |
| POST | `/api/rooms/{roomId}/resign` | `{"playerId":"..."}` | 200 `RoomState` |
| GET | `/api/rooms/{roomId}/history` | — | 200 `GameHistory` |

En `moves` se puede añadir `"promotion"` con `Q`, `R`, `B` o `N`. Si un peón corona sin indicarlo, se convierte en dama.

**`RoomState`**

```json
{
  "roomId": "0b0e...", "inviteCode": "ABC234",
  "whitePlayer": "Ana", "blackPlayer": "Luis",
  "status": "IN_PROGRESS", "currentTurn": "BLACK", "check": false,
  "result": null, "winner": null,
  "board": [["bR", "bN", "..."], ["..."]],
  "moves": [{"from": "e2", "to": "e4", "piece": "wP", "capturedPiece": null,
             "promotion": null, "timestamp": "2026-01-01T10:00:00Z"}]
}
```

- `status`: `WAITING_FOR_PLAYER`, `IN_PROGRESS` o `FINISHED`.
- `result`: `CHECKMATE`, `STALEMATE`, `RESIGNATION` o `null`.
- `board`: matriz de 8×8 desde la fila 8 hasta la 1. Cada casilla es color + pieza (`wK`, `bP`) o una cadena vacía.

**`PlayerSession`**: `playerId`, `username`, `assignedColor` y `room` (un `RoomState`). El `playerId` identifica al jugador en sus jugadas y solo se le entrega a él.

**`GameHistory`**: `room`, `createdAt` y `positions`, con el tablero inicial y el que queda tras cada jugada.

### Errores

Todos devuelven `{"error": "descripción"}`.

| Código | Cuándo |
|--------|--------|
| 400 | Movimiento no válido, turno incorrecto, sala llena, datos incompletos o JSON mal formado |
| 404 | Sala, código o ruta inexistente |
| 405 | Método no admitido en esa ruta |
| 500 | Error interno |

Si el servidor no responde, el frontend muestra «Sin conexión: reintentando...» y se recupera solo cuando vuelve.

---

## 7. Modelo de datos y persistencia

| Entidad | Datos |
|---------|-------|
| `User` | id, nombre |
| `Room` | id, código de invitación de 6 caracteres, jugador blanco, jugador negro, partida |
| `Game` | id, tablero, jugadas, fecha de creación, turno, estado, resultado, ganador |
| `Move` | origen, destino, pieza, pieza capturada, promoción, fecha |

`JsonFileRoomRepository` guarda todas las salas en `data/rooms.json` después de cada cambio. Escribe primero en un fichero temporal y luego lo sustituye de forma atómica, para no dejar datos a medias. Al arrancar recupera las salas, así que una partida continúa después de reiniciar el servidor. La carpeta `data/` está excluida del repositorio.

### Conexión entre usuarios

1. Quien crea la sala juega con blancas y recibe un código. Se evitan caracteres que se confunden, como `0`/`O` o `1`/`I`.
2. El rival escribe el código o elige la sala en la lista, y juega con negras.
3. La partida empieza en cuanto se une. Una sala completa rechaza a más jugadores.

---

## 8. Reglas de ajedrez validadas

Todas se validan en el backend:

- Movimiento y captura de cada pieza, sin saltar sobre otras (salvo el caballo).
- Turnos y pertenencia del jugador a la sala.
- Jaque: no se puede dejar al rey propio atacado.
- Enroque corto y largo, solo si el rey y la torre no se han movido, el camino está libre y el rey no pasa por casillas atacadas.
- Promoción a dama, torre, alfil o caballo.
- Final por jaque mate, ahogado (tablas) o abandono.

El derecho a enrocar se deduce de las jugadas registradas, por lo que se conserva tras un reinicio sin guardar datos adicionales.

---

## 9. Idea propia: reproductor de partidas

Desde la pantalla inicial, **Ver partida** abre cualquier partida registrada, terminada o en curso, y permite recorrerla: ir al principio o al final, avanzar, retroceder, saltar a una jugada concreta o reproducirla automáticamente.

**Por qué encaja:** el proyecto pide registrar las partidas para consultarlas después, y una lista de coordenadas es difícil de interpretar. El reproductor convierte ese registro en algo útil para repasar una partida.

**Cómo está hecho:** `Game.replay()` reconstruye las posiciones en el dominio aplicando las jugadas registradas, y `GameHistoryUseCase` las publica. El frontend solo se mueve por ellas con `GameReplay`, así que no duplica ninguna regla de ajedrez.

---

## 10. Verificación

### Pruebas automatizadas

`mvn test` ejecuta 36 pruebas:

| Área | Pruebas |
|------|---------|
| Reglas | `MoveValidatorTest`, `SpecialMovesTest`, `PromotionTest`, `GameEndTest`, `ChessDomainTest` |
| Generación de movimientos | `PerftTest` compara el número de secuencias legales con los valores publicados (20, 400 y 8902 desde la posición inicial; 48 y 2038 en la posición *Kiwipete*, donde el valor publicado es 2039 porque cuenta una captura al paso) |
| Casos de uso del backend | `ChessRoomServiceTest`, con repositorio en memoria e intentos simultáneos de unirse a una sala |
| Persistencia | `JsonFileRoomRepositoryTest`, que recarga el fichero como tras un reinicio |
| HTTP y errores | `ChessHttpServerTest` |
| Frontend | `PlayGameServiceTest` y `GameReplayTest`, que sustituyen la red por `FakeChessServerGateway` |
| Contrato entre ambos | `HttpChessServerGatewayTest`, con el cliente real contra el servidor real |

### Comprobación de extremo a extremo

Realizada con el backend y dos ventanas del frontend abiertas a la vez, partiendo de una copia limpia:

| Comprobación | Resultado |
|--------------|-----------|
| Crear una sala y unirse desde la lista | La partida empieza en ambas ventanas |
| Ocho jugadas alternas con enroque | Los dos tableros coinciden |
| Mover la torre de `a1` a `a5` con el camino bloqueado | Aviso «Invalid move from a1 to a5» |
| Reiniciar el backend | La partida conserva sus 8 jugadas |
| Jaque mate del pastor | Ambas ventanas muestran el resultado |
| Abrir la partida en el reproductor | Se recorren sus 7 jugadas |
| `GET /api/rooms/nope` | 404 `{"error":"Room not found: nope"}` |
| `POST /api/rooms` con `{bad` | 400 `{"error":"Malformed JSON body"}` |

---

## 11. Límites conocidos

- **Reglas:** no se admite la captura al paso. Tampoco se detectan las tablas por repetición, por la regla de los 50 movimientos ni por material insuficiente, y no se pueden acordar tablas.
- **Comunicación:** al usar *polling*, la jugada del rival tarda hasta 1,5 segundos en aparecer. Los mensajes de error del servidor están en inglés.
- **Sesiones:** no hay cuentas ni contraseñas. Si se cierra el frontend, la partida se conserva, pero ese jugador no puede volver a ocupar su puesto.
- **Desconexión del rival:** no se detecta; el otro jugador sigue viendo su turno y puede abandonar.
- **Concurrencia:** los casos de uso se ejecutan de uno en uno y se reescribe el fichero completo en cada cambio. Es suficiente para uso local, no para muchas partidas simultáneas.
- **Privacidad:** la lista muestra todas las salas con su código, por lo que no hay salas privadas.
