# herbit-mcp-server

Servidor MCP propio que le da a Claude acceso de **solo lectura** a los datos del propio
concesionario (citas, documentos de vehículos, clientes), consultando directamente la base
de datos de esta aplicación. Es el ejemplo de "MCP propio" de la guía de Claude para este repo.

## Herramientas

- `herbit_listar_citas` — citas agendadas, filtrables por estado y rango de fechas.
- `herbit_documentos_por_vencer` — SOAT/tecnomecánica/etc. por vencer o vencidos, con el cliente dueño.
- `herbit_buscar_cliente` — busca un cliente por nombre, email o placa y muestra sus vehículos.

## Por qué un usuario de base de datos aparte

Este servidor **nunca** debe usar las credenciales de la propia aplicación (el usuario `root`
de `application.properties`). Crea un usuario dedicado, de solo `SELECT`, siguiendo el
principio de mínimo privilegio:

```sql
CREATE USER 'mcp_readonly'@'localhost' IDENTIFIED BY 'una-clave-solo-para-esto';
GRANT SELECT ON autoconcesionario_db.* TO 'mcp_readonly'@'localhost';
FLUSH PRIVILEGES;
```

## Configuración

```bash
cd tools/mcp-herbit-server
npm install
npm run build
```

Variables de entorno (ninguna tiene un default con credenciales reales):

| Variable      | Descripción                          | Default local           |
|---------------|---------------------------------------|--------------------------|
| `DB_HOST`     | Host de MySQL                         | `localhost`               |
| `DB_PORT`     | Puerto de MySQL                       | `3306`                     |
| `DB_NAME`     | Base de datos                         | `autoconcesionario_db`      |
| `DB_USER`     | Usuario de solo lectura (obligatorio) | —                            |
| `DB_PASSWORD` | Password de ese usuario (obligatorio) | —                            |

El servidor falla rápido y con un mensaje claro si `DB_USER`/`DB_PASSWORD` no están definidos.

## Registrarlo en Claude Code

Ya está declarado en `.mcp.json` en la raíz del repo. Define `HERBIT_MCP_DB_USER` y
`HERBIT_MCP_DB_PASSWORD` en tu entorno (o en `.claude/settings.local.json`, que no se sube a git)
antes de abrir Claude Code para que pueda conectarse.

## Probarlo manualmente

```bash
DB_USER=mcp_readonly DB_PASSWORD=tu-clave npx @modelcontextprotocol/inspector node dist/index.js
```
