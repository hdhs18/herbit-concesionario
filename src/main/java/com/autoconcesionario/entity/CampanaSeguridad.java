package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "campanas_seguridad")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CampanaSeguridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    // Marca afectada (null = todas las marcas)
    @Column(length = 50)
    private String marcaAfectada;

    // Modelos afectados (texto libre, ej: "Civic 2019-2021, Accord 2020")
    @Column(length = 300)
    private String modelosAfectados;

    @Column(nullable = false)
    private LocalDate fechaPublicacion;

    private LocalDate fechaVigencia;

    // Tipo: RECALL, INSPECCION, ACTUALIZACION_SOFTWARE, INFORMATIVA
    @Column(length = 30)
    private String tipo = "INFORMATIVA";

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(updatable = false)
    private LocalDateTime fechaCreacion;

    @PrePersist
    protected void onCreate() {
        fechaCreacion = LocalDateTime.now();
    }

    public String getTipoTexto() {
        return switch (tipo != null ? tipo : "") {
            case "RECALL" -> "Llamado a revisión (Recall)";
            case "INSPECCION" -> "Inspección requerida";
            case "ACTUALIZACION_SOFTWARE" -> "Actualización de software";
            default -> "Informativa";
        };
    }

    public String getTipoColor() {
        return switch (tipo != null ? tipo : "") {
            case "RECALL" -> "rojo";
            case "INSPECCION" -> "amarillo";
            case "ACTUALIZACION_SOFTWARE" -> "azul";
            default -> "verde";
        };
    }
}
