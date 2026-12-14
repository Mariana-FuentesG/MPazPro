package cl.duoc.mpazpro.api.observacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mpazpro.api.comun.Excepciones;
import cl.duoc.mpazpro.api.observacion.ObservacionDtos.ObservacionRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ObservacionServiceTest {

    @Mock ObservacionRepository repositorio;
    ObservacionService servicio;
    final Instant ahora = Instant.parse("2026-11-20T12:00:00Z");

    @BeforeEach
    void preparar() {
        servicio = new ObservacionService(repositorio, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private Observacion existente() {
        Observacion o = new Observacion();
        o.setId(5L);
        o.setEstudianteId(301L);
        o.setDocenteId(200L);
        o.setCodigoOa("MA02 OA 09");
        o.setTexto("Texto original de prueba");
        o.setCreadaEn(ahora);
        o.setModificadaEn(ahora);
        return o;
    }

    @Test
    void crearGuardaConFechasYTextoLimpio() {
        when(repositorio.save(any(Observacion.class))).thenAnswer(i -> i.getArgument(0));
        Observacion o = servicio.crear(new ObservacionRequest(301L, 200L, "ma02 oa 09", "  Avanza bien en sumas  "));
        assertThat(o.getTexto()).isEqualTo("Avanza bien en sumas");
        assertThat(o.getCodigoOa()).isEqualTo("MA02 OA 09");
        assertThat(o.getCreadaEn()).isEqualTo(ahora);
    }

    @Test
    void otroDocenteNoPuedeEditar() {
        when(repositorio.findById(5L)).thenReturn(Optional.of(existente()));
        assertThatThrownBy(() -> servicio.actualizar(5L, new ObservacionRequest(301L, 201L, "MA02 OA 09", "Texto nuevo largo")))
                .isInstanceOf(Excepciones.Conflicto.class);
    }

    @Test
    void elMismoDocenteEdita() {
        when(repositorio.findById(5L)).thenReturn(Optional.of(existente()));
        when(repositorio.save(any(Observacion.class))).thenAnswer(i -> i.getArgument(0));
        Observacion o = servicio.actualizar(5L, new ObservacionRequest(301L, 200L, "MA02 OA 09", "Texto nuevo largo"));
        assertThat(o.getTexto()).isEqualTo("Texto nuevo largo");
    }

    @Test
    void eliminarBorraLaObservacion() {
        Observacion o = existente();
        when(repositorio.findById(5L)).thenReturn(Optional.of(o));
        servicio.eliminar(5L);
        verify(repositorio).delete(o);
    }

    @Test
    void eliminarInexistenteLanza404() {
        when(repositorio.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.eliminar(9L)).isInstanceOf(Excepciones.NoEncontrado.class);
    }
}
