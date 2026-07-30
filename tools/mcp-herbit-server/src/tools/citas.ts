import { z } from "zod";
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { query } from "../db.js";
import { CHARACTER_LIMIT } from "../constants.js";

const ESTADOS = ["PENDIENTE", "CONFIRMADA", "CANCELADA", "COMPLETADA", "TODAS"] as const;

const ListarCitasInputSchema = z
  .object({
    estado: z
      .enum(ESTADOS)
      .default("TODAS")
      .describe("Filtra por estado de la cita, o 'TODAS' para no filtrar"),
    desde: z
      .string()
      .regex(/^\d{4}-\d{2}-\d{2}$/, "Formato esperado: YYYY-MM-DD")
      .optional()
      .describe("Fecha mínima de la cita (inclusive), formato YYYY-MM-DD"),
    hasta: z
      .string()
      .regex(/^\d{4}-\d{2}-\d{2}$/, "Formato esperado: YYYY-MM-DD")
      .optional()
      .describe("Fecha máxima de la cita (inclusive), formato YYYY-MM-DD"),
    limit: z.number().int().min(1).max(100).default(20).describe("Máximo de resultados"),
  })
  .strict();

type ListarCitasInput = z.infer<typeof ListarCitasInputSchema>;

interface CitaRow {
  id: number;
  tipo: string;
  fecha: string;
  hora: string;
  estado: string;
  descripcion: string | null;
  cliente_nombre: string;
  cliente_email: string;
  placa: string | null;
  marca: string | null;
  modelo: string | null;
}

export function registerCitasTools(server: McpServer): void {
  server.registerTool(
    "herbit_listar_citas",
    {
      title: "Listar citas de Herbit Concesionario",
      description: `Lista las citas agendadas por los clientes (mantenimiento, revisión técnica, prueba de manejo, garantía, asesoría), con el cliente y el vehículo asociado.

Args:
  - estado ('PENDIENTE'|'CONFIRMADA'|'CANCELADA'|'COMPLETADA'|'TODAS'): filtra por estado (default: 'TODAS')
  - desde (string YYYY-MM-DD, opcional): fecha mínima de la cita
  - hasta (string YYYY-MM-DD, opcional): fecha máxima de la cita
  - limit (number, 1-100): máximo de resultados (default: 20)

Returns:
  Lista de citas ordenadas por fecha/hora ascendente, con cliente, vehículo, tipo y estado.

Examples:
  - "¿Qué citas pendientes hay esta semana?" -> estado='PENDIENTE', desde y hasta de la semana actual
  - "¿Cuántas citas se completaron el mes pasado?" -> estado='COMPLETADA', desde/hasta del mes pasado

Error Handling:
  - Devuelve "No se encontraron citas con esos filtros." si la búsqueda no arroja resultados.`,
      inputSchema: ListarCitasInputSchema,
      annotations: {
        readOnlyHint: true,
        destructiveHint: false,
        idempotentHint: true,
        openWorldHint: false,
      },
    },
    async (params: ListarCitasInput) => {
      try {
        const conditions: string[] = [];
        const values: unknown[] = [];

        if (params.estado !== "TODAS") {
          conditions.push("c.estado = ?");
          values.push(params.estado);
        }
        if (params.desde) {
          conditions.push("c.fecha >= ?");
          values.push(params.desde);
        }
        if (params.hasta) {
          conditions.push("c.fecha <= ?");
          values.push(params.hasta);
        }

        const where = conditions.length ? `WHERE ${conditions.join(" AND ")}` : "";
        values.push(params.limit);

        const rows = await query<CitaRow>(
          `SELECT c.id, c.tipo, c.fecha, c.hora, c.estado, c.descripcion,
                  u.nombre AS cliente_nombre, u.email AS cliente_email,
                  v.placa, v.marca, v.modelo
             FROM citas c
             JOIN usuarios u ON u.id = c.usuario_id
             LEFT JOIN vehiculos v ON v.id = c.vehiculo_id
             ${where}
             ORDER BY c.fecha ASC, c.hora ASC
             LIMIT ?`,
          values
        );

        if (rows.length === 0) {
          return { content: [{ type: "text" as const, text: "No se encontraron citas con esos filtros." }] };
        }

        const lines = [`# Citas (${rows.length})`, ""];
        for (const r of rows) {
          const vehiculo = r.placa ? `${r.marca} ${r.modelo} (${r.placa})` : "sin vehículo asociado";
          lines.push(
            `- **${r.fecha} ${r.hora}** · ${r.tipo} · ${r.estado} — ${r.cliente_nombre} (${r.cliente_email}), ${vehiculo}` +
              (r.descripcion ? ` — "${r.descripcion}"` : "")
          );
        }

        let text = lines.join("\n");
        if (text.length > CHARACTER_LIMIT) {
          text = text.slice(0, CHARACTER_LIMIT) + "\n\n[Respuesta truncada — reduce 'limit' o agrega filtros]";
        }

        return {
          content: [{ type: "text" as const, text }],
          structuredContent: { count: rows.length, citas: rows },
        };
      } catch (error) {
        return {
          content: [
            {
              type: "text" as const,
              text: `Error consultando citas: ${error instanceof Error ? error.message : String(error)}`,
            },
          ],
        };
      }
    }
  );
}
