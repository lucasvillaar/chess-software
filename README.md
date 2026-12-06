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