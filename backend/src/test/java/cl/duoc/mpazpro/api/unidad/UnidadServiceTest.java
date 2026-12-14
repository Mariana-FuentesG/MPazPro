package cl.duoc.mpazpro.api.unidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mpazpro.api.comun.Excepciones;
import cl.duoc.mpazpro.api.unidad.UnidadDtos.UnidadRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UnidadServiceTest {

    @Mock UnidadRepository repositorio;
    UnidadService servicio;
    final Instant ahora = Instant.parse("2026-11-20T12:00:00Z");

    @BeforeEach
    void preparar() {
        servicio = new UnidadService(repositorio, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private UnidadRequest request(String codigo) {
        return new UnidadRequest(2, "Sumo y resto hasta el 100", "", codigo,
                "Sumar y restar números hasta 100 con decenas.", "Números", "Propio");
    }

    private Unidad unidad(long id, EstadoUnidad estado) {
        Unidad u = new Unidad();
        u.setId(id);
        u.setEstado(estado);
        u.setCodigoOa("MA02 OA 09");
        u.setCreadaEn(ahora);
        u.setModificadaEn(ahora);
        return u;
    }

    @Test
    void crearQuedaEnBorradorYNormalizaElCodigo() {
        when(repositorio.findByCodigoOa("MA02 OA 09")).thenReturn(Optional.empty());
        when(repositorio.save(any(Unidad.class))).thenAnswer(i -> i.getArgument(0));

        Unidad u = servicio.crear(request(" ma02 oa 09 "));

        assertThat(u.getEstado()).isEqualTo(EstadoUnidad.BORRADOR);
        assertThat(u.getCodigoOa()).isEqualTo("MA02 OA 09");
        assertThat(u.getCreadaEn()).isEqualTo(ahora);
    }

    @Test
    void crearRechazaCodigoRepetido() {
        when(repositorio.findByCodigoOa("MA02 OA 09")).thenReturn(Optional.of(unidad(1, EstadoUnidad.BORRADOR)));
        assertThatThrownBy(() -> servicio.crear(request("MA02 OA 09")))
                .isInstanceOf(Excepciones.Conflicto.class);
        verify(repositorio, never()).save(any());
    }

    @Test
    void editarUnaUnidadPublicadaLaDevuelveARevision() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(unidad(1, EstadoUnidad.PUBLICADO)));
        when(repositorio.findByCodigoOa("MA02 OA 09")).thenReturn(Optional.of(unidad(1, EstadoUnidad.PUBLICADO)));
        when(repositorio.save(any(Unidad.class))).thenAnswer(i -> i.getArgument(0));

        Unidad u = servicio.actualizar(1L, request("MA02 OA 09"));

        assertThat(u.getEstado()).isEqualTo(EstadoUnidad.EN_REVISION);
    }

    @Test
    void cambiarEstadoValidaLaTransicion() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(unidad(1, EstadoUnidad.BORRADOR)));
        assertThatThrownBy(() -> servicio.cambiarEstado(1L, EstadoUnidad.PUBLICADO))
                .isInstanceOf(Excepciones.Conflicto.class);
    }

    @Test
    void cambiarEstadoPermitido() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(unidad(1, EstadoUnidad.EN_REVISION)));
        when(repositorio.save(any(Unidad.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(servicio.cambiarEstado(1L, EstadoUnidad.AUTORIZADO).getEstado())
                .isEqualTo(EstadoUnidad.AUTORIZADO);
    }

    @Test
    void noSePuedeEliminarUnaUnidadPublicada() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(unidad(1, EstadoUnidad.PUBLICADO)));
        assertThatThrownBy(() -> servicio.eliminar(1L)).isInstanceOf(Excepciones.Conflicto.class);
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(repositorio.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.obtener(9L)).isInstanceOf(Excepciones.NoEncontrado.class);
    }

    @Test
    void listarFiltraPorEstado() {
        when(repositorio.findByEstadoOrderByAsignaturaIdAscTituloAsc(EstadoUnidad.PUBLICADO))
                .thenReturn(List.of(unidad(1, EstadoUnidad.PUBLICADO)));
        assertThat(servicio.listar(EstadoUnidad.PUBLICADO)).hasSize(1);
    }
}
