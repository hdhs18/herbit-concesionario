#!/usr/bin/env node
/**
 * MCP server for Herbit Concesionario's own data: appointments (citas),
 * vehicle document expirations, and client/vehicle lookup. Read-only —
 * intended for a dedicated low-privilege DB user (see README.md).
 */
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { registerCitasTools } from "./tools/citas.js";
import { registerDocumentosTools } from "./tools/documentos.js";
import { registerClientesTools } from "./tools/clientes.js";

const server = new McpServer({
  name: "herbit-mcp-server",
  version: "1.0.0",
});

registerCitasTools(server);
registerDocumentosTools(server);
registerClientesTools(server);

async function main(): Promise<void> {
  const transport = new StdioServerTransport();
  await server.connect(transport);
  console.error("herbit-mcp-server corriendo por stdio");
}

main().catch((error) => {
  console.error("Error fatal:", error);
  process.exit(1);
});
