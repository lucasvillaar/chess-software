# Chess Software — Sistema de Salas de Ajedrez

Proyecto individual de **Ingeniería del Software II** (ULPGC).

## Descripción
Sistema cliente-servidor para la creación de salas de ajedrez, conexión entre jugadores mediante códigos de invitación y registro persistente de partidas, diseñado bajo **Arquitectura Hexagonal** tanto en backend como en frontend.

## Requisitos y entorno
- **JDK:** Oracle OpenJDK 27
- **Gestor de dependencias:** Maven 3.9+
- **Rama principal:** `main`

## Estructura actual del proyecto
```text
src/
├── main/java/es/ulpgc/is2/chess/
│   ├── backend/
│   │   ├── domain/           # Entidades, objetos valor y reglas puras de ajedrez
│   │   ├── application/      # DTOs y casos de uso de gestión de salas y partidas
│   │   └── infrastructure/   # (En desarrollo) Adaptadores HTTP y de persistencia
│   └── frontend/             # (En desarrollo) Interfaz gráfica y adaptador cliente
└── test/java/es/ulpgc/is2/chess/
    └── backend/domain/       # Pruebas unitarias del modelo de dominio