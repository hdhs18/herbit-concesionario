package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "consultas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Consulta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 30)
    private String categoria; // TECNICA, DOCUMENTOS, GARANTIA, FINANCIACION, GENERAL

    @Column(nullable = false, length = 200)
    private String asunto;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Column(columnDefinition = "TEXT")
    private String respuesta;

    /** Respuesta inmediata generada por Sofía (IA) */
    @Column(columnDefinition = "TEXT")
    private String respuestaIA;

    /** true cuando respuestaIA fue generada automáticamente */
    @Column(nullable = false)
    private Boolean esRespuestaIA = false;

    @Column(nullable = false, length = 20)
    private String estado = "ABIERTA"; // ABIERTA, EN_PROCESO, RESUELTA

    private LocalDateTime fechaRespuesta;

    @Column(updatable = false)
    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaActualizacion;

    @PrePersist
    protected void onCreate() {
        fechaCreacion = LocalDateTime.now();
        fechaActualizacion = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        fechaActualizacion = LocalDateTime.now();
    }

    public String getCategoriaTexto() {
        return switch (categoria) {
            case "TECNICA" -> "Técnica";
            case "DOCUMENTOS" -> "Documentos";
            case "GARANTIA" -> "Garantía";
            case "FINANCIACION" -> "Financiación";
            default -> "General";
        };
    }

    public String getEstadoColor() {
        return switch (estado) {
            case "RESUELTA" -> "verde";
            case "EN_PROCESO" -> "amarillo";
            default -> "rojo";
        };
    }
}
