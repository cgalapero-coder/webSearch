# webSearch

Servicio REST loc de búsqueda sobre un índice OpenSearch poblado con Apache
Nutch. `webSearch` no se conecta a MongoDB, no usa `manageDatabase`, no clasifica
fiabilidad o riesgos y no genera resúmenes con IA. Su endpoint lee únicamente lo
que ya está indexado; el crawling es una operación separada.

## Compatibilidad elegida

| Componente | Versión | Motivo / estado |
|---|---:|---|
| Java | 21 | ineado con la base Java documentada para manageDatabase y compatible con Spring Boot. |
| Spring Boot | 4.1.2 | Alineado con los servicios AutomaticBroker documentados; el código vecino no está presente en este checkout para verificar su build. |
| Apache Nutch | 1.23 | Incluye `indexer-opensearch-1x`; el Nutch 2.4 publicado no contiene ese plugin. |
| Plugin Nutch OpenSearch | 1.23 source, cliente `opensearch-rest-high-level-client` 1.3.8 | El `ivy.xml` fija 1.3.8; el código usa `RestHighLevelClient` sobre HTTP. |
| OpenSearch | 1.3.20 | Último parche disponible de la línea 1.x compatible con ese writer legado. |
| Cliente REST de este servicio | `opensearch-rest-high-level-client` 1.3.8 | Mismo nivel de API compatible usado por Nutch. |
| Compatibilidad Jackson | `jackson-databind` 2.21.7 | Completa Jackson 2 transitivo del cliente legado junto al Jackson 3 de Spring Boot 4. |

OpenSearch 3.10.1 es la versión más nueva observada en Maven Central (25 nov
2026), pero no es compatible con el plugin de Nutch 1.x probado aquí. La línea
OpenSearch 1.3 es antigua y fuera de soporte: queda limitada a un prototipo
local aislado, sin datos sensibles ni exposición pública. Antes de evolucionar
a producción habrá que sustituir/actualizar el writer de Nutch por una vía que
soporte OpenSearch mantenido y actualizar servidor y cliente conjuntamente.
Nutch 1.23 fue escogido frente al 2.4 porque su distribución sí incluye el
plugin requerido; no significa que 1.23 sea la versión más nueva de Nutch.

Nota sobre una discrepancia encontrada: el README del plugin menciona
`TransportClient`/puerto 9300, pero `OpenSearch1xIndexWriter.makeClient()` crea
un `RestHighLevelClient` con `HttpHost`, y el
`conf/index-writers.xml.template` oficial usa el endpoint REST en 9200. Este
prototipo sigue el código y la plantilla ejecutable, no ese texto desactualizado.

Fuentes consultadas:

- Apache Nutch `release-1.23`, `src/plugin/indexer-opensearch-1x/README.md`,
  `ivy.xml` y `OpenSearch1xIndexWriter.java`: plugin de indexación, cliente
  1.3.8 y mecanismo REST.
- Apache Nutch `release-1.23`, `src/plugin/indexer-opensearch-1x/plugin.xml`:
  dependencias del plugin.
- Apache Nutch `release-2.4`, `src/plugin/`: no contiene writer OpenSearch.
- Maven Central metadata para `org.apache.nutch:nutch` (1.23/2.4),
  `org.opensearch:opensearch` (1.3.20 y 3.10.1) y
  `org.opensearch.client:opensearch-rest-high-level-client` (1.3.8).

## Arquitectura

```text
seeds/urls.txt
    -> Apache Nutch 1.23 (crawl acotado, robots y descubrimiento multi-dominio)
    -> plugin oficial indexer-opensearch-1x
    -> OpenSearch 1.3.x, índice técnico

discoverSystem --GET /api/v1/search?q=...--> webSearch
                                                -> OpenSearch existente
                                                <- JSON de resultados
```

Nutch se ejecuta por separado del proceso web y no se inicia por petición de
búsqueda. Si el índice aún no contiene documentos, la API responde `200` con
`{"results":[]}`. La operación `/actuator/health` permite ver estado resumido,
sin exponer detalles del índice ni configuración.

## API provisional

`GET /api/v1/search?q=<texto>&limit=<opcional>&requiredTitleAny=<alternativas>&requiredAny=<alternativas>&requiredUrlAny=<alternativas>`

Ejemplo:

```bash
curl --get "http://127.0.0.1:8093/api/v1/search" \
  --data-urlencode "q=European investment funds" \
  --data-urlencode "limit=5" \
  --data-urlencode "requiredTitleAny=ETF|fund|equity" \
  --data-urlencode "requiredAny=price|market data|holdings" \
  --data-urlencode "requiredUrlAny=etf|funds|market-data"
```

Cada parámetro `requiredTitleAny` exige que una de sus frases alternativas
aparezca en el título. Cada `requiredAny` exige una alternativa en el título o el
contenido. Se pueden repetir estos parámetros; todos los grupos deben coincidir.
`requiredUrlAny` exige que una alternativa de cada grupo aparezca en la URL
indexada. También se puede repetir; todos sus grupos deben coincidir.
Con grupos, `q` aporta relevancia adicional; sin grupos, `q` requiere al menos
dos términos coincidentes.

Respuesta (`reason` se deriva del título disponible; `details` es un fragmento
indexado/highlight; `risks` queda vacío para que lo evalúe `discoverSystem`):

```json
{
  "results": [
    {
      "site": "https://example.org/document",
      "reason": "Página indexada con el título: Example document",
      "details": "Extracto de texto encontrado...",
      "risks": []
    }
  ]
}
```

### Texto completo de una URL

`GET /api/v1/documents?url=<url>` devuelve el texto indexado de esa URL exacta
(prueba también con o sin barra final). Lo usa BI para extraer instrumentos de
la página entera en lugar del extracto de búsqueda:

```json
{"url":"https://…","title":"…","content":"…","contentLength":9764,"truncated":false,"indexedAt":"2026-12-07T12:11:14.463Z"}
```

`content` se corta en `WEBSEARCH_DOCUMENT_MAX_LENGTH` caracteres. Si la URL no
está indexada responde `404 DOCUMENT_NOT_FOUND`; si la URL no es HTTP(S) válida,
`400`; si OpenSearch no responde, `503`.

No se inventan páginas ni resúmenes. El buscador consulta texto de los campos
Nutch `title` y `content`, con un límite configurable. Una consulta vacía,
demasiado larga o un límite fuera del rango devuelven `400`. Si OpenSearch no
está disponible, devuelve `503` sin reflejar contenido de consulta en la
respuesta. Cada búsqueda válida completada registra en `INFO` la consulta, los grupos
`requiredTitleAny` y `requiredAny`, el número de sitios y hasta dos términos temáticos; además registra `site` y
`reason` por resultado, pero no los extractos. Estos detalles tienen un TODO
para bajar su nivel a `DEBUG` cuando termine la observación.

## Requisitos

- JDK 21 o superior.
- Docker con el plugin Compose, para el OpenSearch aislado local.
- Apache Nutch 1.23 binary distribution con el plugin
  `indexer-opensearch-1x` presente/compilado.
- Python 3 para renderizar el archivo `index-writers.xml`.

La ejecución en esta sesión solo dispone de Java 27; Maven, Docker y OpenSearch
no están instalados, por lo que la integración real del crawler y el índice no
se ha podido ejecutar aquí. El build y las pruebas del proyecto se verifican
aparte con Maven Wrapper.

## Configuración

Duplica `.env.example` a `.env` desde este directorio. Docker Compose lee `.env`;
la aplicación Spring Boot también necesita que las variables estén exportadas
al proceso. No se requieren credenciales en este perfil local: el contenedor
desactiva Security y publica el endpoint REST únicamente en `127.0.0.1`. No
usar esta configuración sin autenticación en una red compartida.

| Variable | Obligatoria | Default de ejemplo | Consumidor |
|---|---:|---|---|
| `WEBSEARCH_BIND_ADDRESS` | No | `127.0.0.1` | Spring MVC |
| `WEBSEARCH_HTTP_PORT` | No | `8093` | Spring MVC |
| `WEBSEARCH_OPENSEARCH_URL` | No | `http://127.0.0.1:9200` | Cliente REST de webSearch |
| `WEBSEARCH_OPENSEARCH_INDEX` | No | `nutch` | Cliente REST y generador del writer Nutch |
| `WEBSEARCH_SEARCH_DEFAULT_LIMIT` | No | `5` | Servicio de búsqueda |
| `WEBSEARCH_SEARCH_MAX_LIMIT` | No | `20` | Servicio de búsqueda |
| `WEBSEARCH_SEARCH_MAX_QUERY_LENGTH` | No | `300` caracteres | Validación de API |
| `WEBSEARCH_SEARCH_EXCERPT_LENGTH` | No | `500` caracteres | Fragmentos de respuesta |
| `WEBSEARCH_DOCUMENT_MAX_LENGTH` | No | `1048576` caracteres | Texto máximo de `/api/v1/documents` |
| `WEBSEARCH_OPENSEARCH_CONNECT_TIMEOUT_MS` | No | `2000` ms | Cliente REST |
| `WEBSEARCH_OPENSEARCH_SOCKET_TIMEOUT_MS` | No | `5000` ms | Cliente REST |
| `OPENSEARCH_HTTP_PORT` | No | `9200` | Mapeo local de Docker Compose |
| `OPENSEARCH_JAVA_OPTS` | No | `-Xms512m -Xmx512m` | JVM del contenedor OpenSearch |
| `OPENSEARCH_REST_HOST` | Sí para crawl | `127.0.0.1` | Writer Nutch |
| `OPENSEARCH_REST_PORT` | Sí para crawl | `9200` | Writer Nutch |
| `WEBSEARCH_NUTCH_CRAWL_DIR` | No | `./nutch/crawl-data` | Script de crawl |
| `WEBSEARCH_NUTCH_ROUNDS` | No | `2` | Script; limita rondas |
| `WEBSEARCH_NUTCH_FETCH_LIST_SIZE` | No | `50` por ronda | Script; limita URLs de cada lista |

El índice técnico y el host/puertos se parametrizan con estas variables. Los
límites de API tienen defaults pequeños; `default-limit` debe ser menor o igual
al máximo.

## Ejecución local en macOS/Linux

```bash
cd webSearch
cp .env.example .env
set -a
source .env
set +a

# Requisito Linux del host Docker; en Docker Desktop se gestiona desde la VM.
docker compose up -d opensearch

# Descargar/descomprimir Apache Nutch 1.23 fuera del repositorio y configurar:
export NUTCH_HOME=/path/to/apache-nutch-1.23

# Ejecutar crawl acotado e indexar con el plugin OpenSearch 1.x.
./scripts/crawl.sh

# En otra terminal, cargar las mismas variables .env y arrancar la API.
bash ./mvnw spring-boot:run
```

Revisa las políticas `robots.txt` y términos de uso de cada semilla antes de
rastrearla. Nutch obedece `robots.txt`, usa un hilo y una pausa mínima de 5 s.
El filtro permite seguir enlaces HTTP/HTTPS de otros dominios; el rastreo queda
limitado a dos rondas, hasta 50 URLs por ronda y una profundidad máxima de tres
saltos desde las semillas. Los sitios que cargan sus listados solo con JavaScript
pueden requerir una URL directa a sus artículos o una integración distinta.

Las URLs candidatas actuales incluyen ESMA Registers, BIS Data Portal y las
páginas oficiales de [Federal Reserve](https://www.federalreserve.gov/newsevents/pressreleases.htm), [ECB](https://www.ecb.europa.eu/home/html/index.en.html), [BLS](https://www.bls.gov/newsroom/home.htm), [Bank of England](https://www.bankofengland.co.uk/news), [Eurostat](https://ec.europa.eu/eurostat/web/main/news), [World Bank](https://www.worldbank.org/en/news/all) y [OECD](https://www.oecd.org/). Para ampliar la cobertura de instrumentos se añadieron los listados oficiales de [acciones Euronext](https://live.euronext.com/en/products/equities/list), [ETF Euronext](https://live.euronext.com/en/products/etfs/list), [fondos Euronext](https://live.euronext.com/en/products/funds/list) y el [buscador de acciones Nasdaq](https://www.nasdaq.com/market-activity/stocks/screener). Para que BI encuentre instrumentos concretos se añadieron además (2026-12-17) la
composición de índices en Wikipedia (IBEX 35, DAX, CAC 40, EURO STOXX 50, FTSE MIB,
AEX, FTSE 100, S&P 500, Nasdaq-100 y Dow Jones), los ficheros oficiales de
símbolos de Nasdaq Trader (`nasdaqlisted.txt` y `otherlisted.txt`) y los listados
de notas de prensa de PR Newswire. `regex-urlfilter.txt` limita esos dominios a
esas páginas (y, en PR Newswire, a `/news-releases/`), para que el rastreo no se
extienda por toda la Wikipedia. GlobeNewswire y Business Wire responden 403 al
rastreador y no se incluyen. Son semillas de exploración: no garantizan cotizaciones completas ni que el contenido dinámico de las tablas sea indexado por Nutch. El rastreo sigue obedeciendo `robots.txt` y mantiene una pausa mínima de cinco segundos, acorde con la regla publicada por ECB. El límite es de 50 URLs por ronda (máximo configurado de dos rondas y profundidad tres); una ejecución real puede devolver menos páginas por puntuación, enlaces y reglas de cada sitio.

## Windows

El microservicio Spring Boot usa `.\mvnw.cmd spring-boot:run`. Para el crawler,
usar WSL2 con Docker Desktop integrado y ejecutar los pasos macOS/Linux desde
la carpeta montada. Nutch 1.23 distribuye `bin/crawl` como script Bash; este
flujo no se ha validado en Windows nativo.

## Pruebas

```bash
bash ./mvnw test
```

Las pruebas unitarias no necesitan Docker, Nutch ni OpenSearch. La prueba real
end-to-end requiere OpenSearch y una distribución de Nutch que contenga el
plugin. Tras el crawl, comprobar que el índice tiene documentos y hacer la
consulta REST de ejemplo.

## Limitaciones del prototipo

- Solo búsqueda textual de contenido ya indexado; sin ranking semántico,
  freshness scheduling, crawling automático ni resumen generado.
- `risks` siempre es una lista vacía. No constituye señal de ausencia de riesgo.
- `reason` es una descripción determinista basada en metadatos/título, no una
  explicación semántica de relevancia.
- El índice y CrawlDb son estado técnico local, no persistencia de negocio.
- No tiene autenticación REST; por defecto se enlaza a loopback. La exposición
  entre servicios requiere acordar autenticación y red antes de desplegar.
- OpenSearch 1.3 es una línea legado necesaria para el plugin seleccionado.
