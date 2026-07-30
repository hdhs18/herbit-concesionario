import mysql from "mysql2/promise";
import { DB_CONFIG } from "./constants.js";

let pool: mysql.Pool | undefined;

export function getPool(): mysql.Pool {
  if (!pool) {
    if (!DB_CONFIG.user || !DB_CONFIG.password) {
      throw new Error(
        "DB_USER y DB_PASSWORD son obligatorios. Usa un usuario de solo lectura " +
          "dedicado para este servidor — nunca las credenciales de la aplicación."
      );
    }
    pool = mysql.createPool({
      ...DB_CONFIG,
      waitForConnections: true,
      connectionLimit: 5,
      dateStrings: true,
      charset: "utf8mb4",
    });
  }
  return pool;
}

export async function query<T>(sql: string, params: unknown[] = []): Promise<T[]> {
  const [rows] = await getPool().query(sql, params);
  return rows as T[];
}
