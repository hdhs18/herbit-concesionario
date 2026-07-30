import { z } from "zod";
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { query } from "../db.js";
import { CHARACTER_LIMIT } from "../constants.js";

const DocumentosPorVencerInputSchema = z
  .object({
    dias: z
      .number()
      .int()
      .min(1)
      .max(365)
      .default(30)
      .describe("Ventana en días hacia adelante para considerar un documento 'por vencer' (default: 30)"),
    incluir_vencidos: z
      .boolean()
      .default(true)
      .describe("Si es true (default), incluye también los documentos ya vencidos"),
    limit: z.number().int().min(1).max(100).default(50).describe("Máximo de resultados"),
  })
  .strict();

type DocumentosPorVencerInput = z.infer<typeof DocumentosPorVencerInputSchema>;

interface DocumentoRow {
  id: number;
  tipo: string;
  aseguradora: string | null;
  numero_poliza: string | null;
  fecha_vencimiento: string;
  dias_para_vencer: number;
  placa: string;
  marca: string;
  modelo: string;
  cliente_nombre: string;
  cliente_email: string;
}

export function registerDocumentosTools(server: McpServer): void {
  server.registerTool(
    "herbit_documentos_por_vencer",
    {
      title: "Documentos de vehículos por vencer o vencidos",
      description: `Lista documentos de vehículos (SOAT, técnico-mecánica, extintor, equipo de carretera, seguro voluntario) que están próximos a vencer o ya vencidos, con el cliente y vehículo dueño del documento.

Args:
  - dias (number, 1-365): ventana en días hacia adelante para "por vencer" (default: 30)
  - incluir_vencidos (boolean): si se incluyen también los ya vencidos (default: true)
  - limit (number, 1-100): máximo de resultados (default: 50)

Returns:
  Lista ordenada por fecha de vencimiento (los más urgentes primero), con días para vencer
  (negativo si ya venció), tipo de documento, vehículo y datos del cliente para contactarlo.

Examples:
  - "¿Qué SOAT vencen esta semana?" -> dias=7
  - "¿Cuántos documentos están vencidos ahora mismo?" -> dias=1, incluir_vencidos=true (filtra en la respuesta los de dias_para_vencer < 0)

Error Handling:
  - Devuelve "No hay documentos en ese rango." si no hay coincidencias.`,
      inputSchema: DocumentosPorVencerInputSchema,
      annotations: {
        readOnlyHint: true,
        destructiveHint: false,
        idempotentHint: true,
        openWorldHint: false,
      },
    },
    async (params: DocumentosPorVencerInput) => {
      try {
        const minFecha = params.incluir_vencidos ? null : "CURDATE()";
        const rows = await query<DocumentoRow>(
          `SELECT d.id, d.tipo, d.aseguradora, d.numero_poliza, d.fecha_vencimiento,
                  DATEDIFF(d.fecha_vencimiento, CURDATE()) AS dias_para_vencer,
                  v.placa, v.marca, v.modelo,
                  u.nombre AS cliente_nombre, u.email AS cliente_email
             FROM documentos_vehiculo d
             JOIN vehiculos v ON v.id = d.vehiculo_id
             JOIN usuarios u ON u.id = v.usuario_id
            WHERE d.activo = TRUE
              AND d.fecha_vencimiento <= CURDATE() + INTERVAL ? DAY
              ${minFecha ? `AND d.fecha_vencimiento >= ${minFecha}` : ""}
            ORDER BY d.fecha_vencimiento ASC
            LIMIT ?`,
          [params.dias, params.limit]
        );

        if (rows.length === 0) {
          return { content: [{ type: "text" as const, text: "No hay documentos en ese rango." }] };
        }

        const lines = [`# Documentos por vencer o vencidos (${rows.length})`, ""];
        for (const r of rows) {
          const estado = r.dias_para_vencer < 0 ? `VENCIDO hace ${-r.dias_para_vencer} días` : `vence en ${r.dias_para_vencer} días`;
          lines.push(
            `- **${r.tipo}** (${r.fecha_vencimiento}, ${estado}) — ${r.marca} ${r.modelo} (${r.placa}) de ${r.cliente_nombre} (${r.cliente_email})`
          );
        }

        let text = lines.join("\n");
        if (text.length > CHARACTER_LIMIT) {
          text = text.slice(0, CHARACTER_LIMIT) + "\n\n[Respuesta truncada — reduce 'dias' o 'limit']";
        }

        return {
          content: [{ type: "text" as const, text }],
          structuredContent: { count: rows.length, documentos: rows },
        };
      } catch (error) {
        return {
          content: [
            {
              type: "text" as const,
              text: `Error consultando documentos: ${error instanceof Error ? error.message : String(error)}`,
            },
          ],
        };
      }
    }
  );
}
