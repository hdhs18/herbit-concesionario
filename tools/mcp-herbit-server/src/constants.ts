export const CHARACTER_LIMIT = 25000;

export const DB_CONFIG = {
  host: process.env.DB_HOST ?? "localhost",
  port: Number(process.env.DB_PORT ?? 3306),
  database: process.env.DB_NAME ?? "autoconcesionario_db",
  user: process.env.DB_USER ?? "",
  password: process.env.DB_PASSWORD ?? "",
};
