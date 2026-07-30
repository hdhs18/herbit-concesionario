package com.autoconcesionario.service;

import com.autoconcesionario.entity.DocumentoVehiculo;
import com.autoconcesionario.entity.Vehiculo;
import com.autoconcesionario.repository.DocumentoVehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaudeServiceTest {

    @Mock
    private DocumentoVehiculoRepository documentoRepository;

    @InjectMocks
    private ClaudeService claudeService;

    @Test
    void preguntarSinApiKeyDevuelveMensajeDeConfiguracion() {
        String respuesta = claudeService.preguntar("¿qué documentos vencen pronto?");

        assertThat(respuesta).contains("anthropic.api.key");
    }

    @Test
    void buscarDocumentosPorVencerDelegaAlRepositorioConLaVentanaCorrecta() {
        LocalDate hoy = LocalDate.now();
        when(documentoRepository.findProximosVencer(hoy, hoy.plusDays(15))).thenReturn(List.of());

        List<DocumentoVehiculo> resultado = claudeService.buscarDocumentosPorVencer(15);

        assertThat(resultado).isEmpty();
    }

    @Test
    void formatearDocumentosListaVaciaDaMensajeClaro() {
        assertThat(claudeService.formatearDocumentos(List.of()))
            .isEqualTo("No hay documentos por vencer en ese rango.");
    }

    @Test
    void formatearDocumentosIncluyeTipoFechaYPlaca() {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setMarca("Toyota");
        vehiculo.setModelo("Corolla");
        vehiculo.setPlaca("ABC123");

        DocumentoVehiculo doc = new DocumentoVehiculo();
        doc.setTipo("SOAT");
        doc.setFechaVencimiento(LocalDate.of(2026, 8, 5));
        doc.setVehiculo(vehiculo);

        String resultado = claudeService.formatearDocumentos(List.of(doc));

        assertThat(resultado)
            .contains("SOAT")
            .contains("2026-08-05")
            .contains("ABC123")
            .contains("Toyota Corolla");
    }

    @Test
    void ejecutarHerramientaConNombreDesconocidoLoInforma() {
        String resultado = claudeService.ejecutarHerramienta("otra_cosa", Map.of());

        assertThat(resultado).contains("Herramienta desconocida");
    }
}
