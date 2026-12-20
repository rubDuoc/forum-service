package com.foro.forum_service;

import com.foro.forum_service.dto.CategoriaRequest;
import com.foro.forum_service.dto.CategoriaResumen;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.ConflictoException;
import com.foro.forum_service.exception.RecursoNoEncontradoException;
import com.foro.forum_service.model.Categoria;
import com.foro.forum_service.repository.CategoriaRepository;
import com.foro.forum_service.repository.TemaRepository;
import com.foro.forum_service.service.AutorizacionService;
import com.foro.forum_service.service.CategoriaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Gestion de categorias: solo ADMIN, nombres unicos y no se borran categorias con temas
class CategoriaServiceTest {

    private CategoriaRepository categorias;
    private TemaRepository temas;
    private AutorizacionService autorizacion;
    private CategoriaServiceImpl service;
    private final Categoria juegos = Datos.categoria(1L, "Juegos");

    @BeforeEach
    void preparar() {
        categorias = mock(CategoriaRepository.class);
        temas = mock(TemaRepository.class);
        autorizacion = mock(AutorizacionService.class);
        service = new CategoriaServiceImpl(categorias, temas, autorizacion);
        when(categorias.findById(1L)).thenReturn(Optional.of(juegos));
        when(categorias.save(any(Categoria.class))).thenAnswer(i -> i.getArgument(0));
        doThrow(new AccesoDenegadoException("Esta operacion requiere rol ADMIN")).when(autorizacion).validarAdmin(4L);
    }

    @Test
    void consultasDeCategorias() {
        CategoriaResumen resumen = new CategoriaResumen(1L, "Juegos", 3L);
        when(categorias.findAll()).thenReturn(List.of(juegos));
        when(categorias.resumenTemasPorCategoria()).thenReturn(List.of(resumen));

        assertThat(service.obtenerTodas()).containsExactly(juegos);
        assertThat(service.obtenerPorId(1L).getNombre()).isEqualTo("Juegos");
        assertThat(service.resumen()).containsExactly(resumen);
        assertThatThrownBy(() -> service.obtenerPorId(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void adminCreaCategoriaConNombreUnico() {
        Categoria creada = service.crear(new CategoriaRequest("Hardware", "PCs y consolas"), 1L);
        assertThat(creada.getNombre()).isEqualTo("Hardware");
        assertThat(creada.getDescripcion()).isEqualTo("PCs y consolas");

        when(categorias.existsByNombreIgnoreCase("juegos")).thenReturn(true);
        assertThatThrownBy(() -> service.crear(new CategoriaRequest("juegos", null), 1L))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void usuarioNormalNoGestionaCategorias() {
        CategoriaRequest request = new CategoriaRequest("Hardware", null);
        assertThatThrownBy(() -> service.crear(request, 4L)).isInstanceOf(AccesoDenegadoException.class);
        assertThatThrownBy(() -> service.actualizar(1L, request, 4L)).isInstanceOf(AccesoDenegadoException.class);
        assertThatThrownBy(() -> service.eliminar(1L, 4L)).isInstanceOf(AccesoDenegadoException.class);
        verify(categorias, never()).save(any());
        verify(categorias, never()).delete(any());
    }

    @Test
    void actualizarPermiteMismoNombreYRechazaUnoExistente() {
        assertThat(service.actualizar(1L, new CategoriaRequest("JUEGOS", "Nueva descripcion"), 1L).getDescripcion())
                .isEqualTo("Nueva descripcion");
        assertThat(service.actualizar(1L, new CategoriaRequest("Videojuegos", null), 1L).getNombre())
                .isEqualTo("Videojuegos");

        when(categorias.existsByNombreIgnoreCase("Noticias")).thenReturn(true);
        assertThatThrownBy(() -> service.actualizar(1L, new CategoriaRequest("Noticias", null), 1L))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void eliminarSoloSiNoTieneTemas() {
        when(temas.existsByCategoriaId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.eliminar(1L, 1L)).isInstanceOf(ConflictoException.class);

        when(temas.existsByCategoriaId(1L)).thenReturn(false);
        service.eliminar(1L, 1L);
        verify(categorias).delete(juegos);
    }
}
