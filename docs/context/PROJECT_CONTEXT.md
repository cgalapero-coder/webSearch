# Contexto del proyecto `webSearch`

Actualizado: 2026-12-18 (rama `feature/SOURCE_DOCUMENTS`). Instantánea para
retomar el trabajo. Fuentes de verdad: el código y el `README.md`. El
contexto de diseño y su historial están en
`automaticBroker/docs/webSearch/webSearch-contexto.md`, y el contexto global
en `automaticBroker/docs/context/PROJECT_CONTEXT.md`.

## 1. Papel

webSearch es el **buscador web local y gratuito** de Automatic Broker:

- Apache Nutch 1.23 rastrea un conjunto acotado de semillas.
- Indexa en OpenSearch 1.3 (índice `nutch`).
- Una API REST Spring Boot consulta ese índice.

No busca en vivo en Internet, no usa MongoDB ni manageDatabase y no genera
resúmenes con IA.

## 2. API (puerto local 8093)

- `GET /api/v1/search?q=&limit=&requiredTitleAny=&requiredAny=&requiredUrlAny=`:
  búsqueda textual con grupos de alternativas obligatorias, separadas por
  `|`. Límite de 1 a 20.
- `GET /api/v1/documents?url=`: texto completo indexado de una URL, con un
  máximo de `WEBSEARCH_DOCUMENT_MAX_LENGTH`. Devuelve 404
  `DOCUMENT_NOT_FOUND` si no está indexada.
- `/actuator/health`.

## 3. Quién lo usa

- **discoverSystem**: ocho consultas periódicas (instrumentos, catálogos,
  recomendaciones, datos y noticias económicas, composición de índices,
  listados oficiales de bolsas y notas de prensa de empresas), con hasta 20
  resultados cada una.
- **BI**:
  - `/api/v1/documents`, para extraer instrumentos de la página entera;
  - `/api/v1/search` con `requiredAny`, para aportar hasta 3 menciones de un
    instrumento como evidencia a la investigación.
- Los clientes Java usan HTTP/1.1.

## 4. Operación

- OpenSearch se levanta con `docker-compose.yml`.
- El rastreo es una operación aparte: `scripts/crawl.sh` y
  `scripts/configure-nutch.py`, con semillas en `nutch/seeds/urls.txt` (30
  URL) y variables `WEBSEARCH_NUTCH_*`.
- Configuración en `mac.env` (`WEBSEARCH_*`, `OPENSEARCH_*`).
- A 2026-12-18 el índice tiene 460 documentos.

## 5. Limitaciones y pendientes

- **Hay pocas noticias indexadas**, así que la investigación de BI se apoya
  sobre todo en las estadísticas. Ampliar semillas y rondas de rastreo es la
  mejora pendiente con más impacto.
- **No hay rastreo programado:** cada rastreo se lanza a mano.
- **OpenSearch 1.3 es una línea antigua**, impuesta por el plugin de Nutch.
  Sirve como prototipo local; para producción habría que actualizar el writer.
- **Sin autenticación REST:** escucha solo en loopback.
