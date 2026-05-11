package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "documentos_vehiculo")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentoVehiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String tipo; // SOAT, TECNOMECANICA, EXTINTOR, EQUIPO_CARRETERA, SEGURO_VOLUNTARIO

    @Column(length = 100)
    private String aseguradora;

    @Column(length = 50)
    private String numeroPoliza;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false)
    private Boolean activo = true;

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;

    // Relación con vehículo
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @PrePersist
    protected void onCreate() {
        fechaCreacion = LocalDateTime.now();
        fechaActualizacion = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        fechaActualizacion = LocalDateTime.now();
    }

    // Días que faltan para vencer
    public long getDiasParaVencer() {
        return ChronoUnit.DAYS.between(LocalDate.now(), fechaVencimiento);
    }

    // Estado visual: VERDE, AMARILLO, ROJO
    public String getEstadoColor() {
        long dias = getDiasParaVencer();
        if (dias < 0) return "ROJO";
        if (dias <= 30) return "AMARILLO";
        return "VERDE";
    }

    // Texto del estado
    public String getEstadoTexto() {
        long dias = getDiasParaVencer();
        if (dias < 0) return "VENCIDO";
        if (dias == 0) return "VENCE HOY";
        if (dias <= 30) return "Vence en " + dias + " días";
        return "Vigente";
    }

    public String getTipoTexto() {
        return switch (tipo) {
            case "SOAT" -> "SOAT";
            case "TECNOMECANICA" -> "Técnico-mecánica";
            case "EXTINTOR" -> "Extintor";
            case "EQUIPO_CARRETERA" -> "Equipo de carretera";
            case "SEGURO_VOLUNTARIO" -> "Seguro voluntario";
            default -> tipo;
        };
    }
}