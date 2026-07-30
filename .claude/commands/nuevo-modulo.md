---
description: Genera Entity + Repository + Service + Controller para un nuevo módulo, siguiendo las convenciones del proyecto
---

Vas a crear un nuevo módulo CRUD para la entidad "$ARGUMENTS" siguiendo EXACTAMENTE las convenciones ya
usadas en este repo (revisa `Cita`, `CitaRepository`, `CitaService` y `CitaController` como referencia antes
de escribir nada).

Convenciones a respetar:
- Paquetes: `entity`, `repository`, `service`, `controller` bajo `com.autoconcesionario`.
- Entity: Lombok `@Data @NoArgsConstructor @AllArgsConstructor`, `@Id` con `IDENTITY`, campos en español,
  `@PrePersist`/`@PreUpdate` para `fechaCreacion`/`fechaActualizacion` si aplica.
- Repository: interfaz `JpaRepository<Entidad, Long>`, con métodos derivados (`findBy...`) en vez de
  `@Query` salvo que la consulta no se pueda expresar así.
- Service: `@RequiredArgsConstructor`, inyecta el repository por constructor, contiene la lógica de negocio
  (no la pongas en el controller).
- Controller: decide si es `@Controller` (vistas Thymeleaf) o `@RestController` (JSON) según cómo se vaya a
  usar; sigue el estilo de rutas en español ya usado (`/citas`, `/consultas`, etc.).
- No agregues tests, seguridad ni endpoints que no se hayan pedido explícitamente.

Antes de escribir código, pregúntame los campos que debe tener la entidad si no los especifiqué en el
argumento. Al terminar, muéstrame un resumen corto de los archivos creados/modificados.
