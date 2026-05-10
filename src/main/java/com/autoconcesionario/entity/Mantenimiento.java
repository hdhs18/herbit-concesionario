package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "mantenimientos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Mantenimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @Column(nullable = false)
    private LocalDate fechaUltimoServicio;

    @Column(nullable = false)
    private Integer kmUltimoServicio;

    @Column(nullable = false)
    private Integer kmProximoServicio;

    @Column(length = 200)
    private String descripcionServicio;

    // Fecha estimada del próximo servicio (opcional, para alertas por tiempo)
    private LocalDate fechaProximoServicio;

    @Column(length = 50)
    private String taller;

    private Double costo;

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

    public int getKmFaltantes(int kmActuales) {
        return kmProximoServicio - kmActuales;
    }

    public String getEstadoColor(int kmActuales) {
        int faltantes = getKmFaltantes(kmActuales);
        if (faltantes <= 0) return "ROJO";
        if (faltantes <= 1000) return "AMARILLO";
        return "VERDE";
    }
}
