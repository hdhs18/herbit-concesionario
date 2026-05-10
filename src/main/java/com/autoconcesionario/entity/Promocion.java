package com.autoconcesionario.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "promociones")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Promocion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(length = 30)
    private String tipo; // DESCUENTO, MANTENIMIENTO, ACCESORIO, FINANCIACION, NUEVO_MODELO

    @Column(nullable = false)
    private LocalDate fechaInicio;

    @Column(nullable = false)
    private LocalDate fechaFin;

    // Destinatarios: TODOS, POR_MARCA, POR_CIUDAD
    @Column(length = 20)
    private String destinatarios = "TODOS";

    @Column(length = 50)
    private String filtroBrand; // Si destinatarios = POR_MARCA

    @Column(length = 50)
    private String filtroCiudad; // Si destinatarios = POR_CIUDAD

    private Boolean enviada = false;

    private LocalDateTime fechaEnvio;

    private Integer totalEnviados = 0;

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(updatable = false)
    private LocalDateTime fechaCreacion;

    @PrePersist
    protected void onCreate() {
        fechaCreacion = LocalDateTime.now();
    }

    public boolean estaVigente() {
        LocalDate hoy = LocalDate.now();
        return !hoy.isBefore(fechaInicio) && !hoy.isAfter(fechaFin);
    }

    public String getTipoTexto() {
        return switch (tipo != null ? tipo : "") {
            case "DESCUENTO" -> "Descuento especial";
            case "MANTENIMIENTO" -> "Promo mantenimiento";
            case "ACCESORIO" -> "Accesorios";
            case "FINANCIACION" -> "Financiación";
            case "NUEVO_MODELO" -> "Nuevo modelo";
            default -> "Promoción";
        };
    }
}
