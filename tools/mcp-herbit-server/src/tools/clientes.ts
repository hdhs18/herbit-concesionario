import { z } from "zod";
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { query } from "../db.js";
import { CHARACTER_LIMIT } from "../constants.js";

const BuscarClienteInputSchema = z
  .object({
    q: z
      .string()
      .min(2, "Escribe al menos 2 caracteres")
      .max(100)
      .describe("Nombre, email o placa a buscar (coincidencia parcial)"),
    limit: z.number().int().min(1).max(50).default(10).describe("Máximo de clientes a devolver"),
  })
  .strict();

type BuscarClienteInput = z.infer<typeof BuscarClienteInputSchema>;

interface ClienteRow {
  id: number;
  nombre: string;
  email: string;
  telefono: string | null;
}

interface VehiculoRow {
  usuario_id: number;
  placa: string;
  marca: string;
  modelo: string;
  anio: number;
}

export function registerClientesTools(server: McpServer): void {
  server.registerTool(
    "herbit_buscar_cliente",
    {
      title: "Buscar cliente de Herbit Concesionario",
      description: `Busca clientes por nombre, email o placa de vehículo, y devuelve sus datos de contacto junto con los vehículos que tienen registrados.

Args:
  - q (string, mínimo 2 caracteres): texto a buscar (nombre, email o placa, coincidencia parcial)
  - limit (number, 1-50): máximo de clientes a devolver (default: 10)

Returns:
  Clientes que coinciden, cada uno con su lista de vehículos (placa, marca, modelo, año).

Examples:
  - "¿Quién es el dueño de la placa ABC123?" -> q='ABC123'
  - "Busca al cliente Laura Gómez" -> q='Laura Gómez'

Error Handling:
  - Devuelve "No se encontraron clientes que coincidan con '<q>'." si no hay resultados.`,
      inputSchema: BuscarClienteInputSchema,
      annotations: {
        readOnlyHint: true,
        destructiveHint: false,
        idempotentHint: true,
        openWorldHint: false,
      },
    },
    async (params: BuscarClienteInput) => {
      try {
        const like = `%${params.q}%`;
        const clientes = await query<ClienteRow>(
          `SELECT DISTINCT u.id, u.nombre, u.email, u.telefono
             FROM usuarios u
             LEFT JOIN vehiculos v ON v.usuario_id = u.id
            WHERE u.rol = 'CLIENTE'
              AND (u.nombre LIKE ? OR u.email LIKE ? OR v.placa LIKE ?)
            LIMIT ?`,
          [like, like, like, params.limit]
        );

        if (clientes.length === 0) {
          return {
            content: [{ type: "text" as const, text: `No se encontraron clientes que coincidan con '${params.q}'.` }],
          };
        }

        const ids = clientes.map((c) => c.id);
        const vehiculos = ids.length
          ? await query<VehiculoRow>(
              `SELECT usuario_id, placa, marca, modelo, anio
                 FROM vehiculos
                WHERE usuario_id IN (${ids.map(() => "?").join(",")}) AND activo = TRUE`,
              ids
            )
          : [];

        const lines = [`# Clientes encontrados (${clientes.length})`, ""];
        for (const c of clientes) {
          lines.push(`## ${c.nombre} (${c.email})`);
          if (c.telefono) lines.push(`- Teléfono: ${c.telefono}`);
          const propios = vehiculos.filter((v) => v.usuario_id === c.id);
          if (propios.length === 0) {
            lines.push("- Sin vehículos registrados");
          } else {
            for (const v of propios) {
              lines.push(`- Vehículo: ${v.marca} ${v.modelo} ${v.anio} (placa ${v.placa})`);
            }
          }
          lines.push("");
        }

        let text = lines.join("\n");
        if (text.length > CHARACTER_LIMIT) {
          text = text.slice(0, CHARACTER_LIMIT) + "\n\n[Respuesta truncada — afina la búsqueda]";
        }

        return {
          content: [{ type: "text" as const, text }],
          structuredContent: { count: clientes.length, clientes, vehiculos },
        };
      } catch (error) {
        return {
          content: [
            {
              type: "text" as const,
              text: `Error buscando clientes: ${error instanceof Error ? error.message : String(error)}`,
            },
          ],
        };
      }
    }
  );
}
