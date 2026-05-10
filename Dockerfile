# ── Etapa 1: Compilar con Maven ───────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

# Instalar Maven
RUN apk add --no-cache maven

WORKDIR /app

# Copiar pom.xml primero (aprovecha el cache de Docker para dependencias)
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Copiar código fuente y compilar
COPY src ./src
RUN mvn package -DskipTests -q

# ── Etapa 2: Imagen final ligera (solo JRE) ────────────────
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Perfil de producción activo
ENV SPRING_PROFILES_ACTIVE=prod

# Copiar el JAR compilado desde la etapa anterior
COPY --from=builder /app/target/*.jar app.jar

# Puerto que expone la app (Railway usa la variable PORT)
EXPOSE 8090

ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-jar", "app.jar"]
