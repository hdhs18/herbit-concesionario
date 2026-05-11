package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

@Entity
@Table(name = "citas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehiculo_id")
    private Vehiculo vehiculo;

    @Column(nullable = false, length = 30)
    private String tipo; // MANTENIMIENTO, REVISION, PRUEBA_MANEJO, GARANTIA, ASESORIA

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE"; // PENDIENTE, CONFIRMADA, CANCELADA, COMPLETADA

    @Column(length = 500)
    private String observacionAdmin;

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

    public String getTipoTexto() {
        return switch (tipo) {
            case "MANTENIMIENTO" -> "Mantenimiento";
            case "REVISION" -> "Revisión técnica";
            case "PRUEBA_MANEJO" -> "Prueba de manejo";
            case "GARANTIA" -> "Garantía";
            case "ASESORIA" -> "Asesoría";
            default -> tipo;
        };
    }

    public String getEstadoColor() {
        return switch (estado) {
            case "CONFIRMADA" -> "verde";
            case "CANCELADA" -> "rojo";
            case "COMPLETADA" -> "azul";
            default -> "amarillo";
        };
    }
}
