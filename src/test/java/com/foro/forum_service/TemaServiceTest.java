package com.foro.forum_service;

import com.foro.forum_service.dto.TemaRequest;
import com.foro.forum_service.dto.TemaResponse;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.RecursoNoEncontradoException;
import com.foro.forum_service.model.Categoria;
import com.foro.forum_service.model.Tema;
import com.foro.forum_service.repository.TemaRepository;
import com.foro.forum_service.service.AutorizacionService;
import com.foro.forum_service.service.CategoriaService;
import com.foro.forum_service.service.TemaServiceImpl;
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

// Temas del foro: publicar, editar/eliminar solo autor o ADMIN, y los baneados no se muestran
class TemaServiceTest {

    private TemaRepository temas;
    private CategoriaService categorias;
    private AutorizacionService autorizacion;
    private TemaServiceImpl service;
    private final Categoria juegos = Datos.categoria(1L, "Juegos");
    private Tema tema;

    @BeforeEach
    void preparar() {
        temas = mock(TemaRepository.class);
        categorias = mock(CategoriaService.class);
        autorizacion = mock(AutorizacionService.class);
        service = new TemaServiceImpl(temas, categorias, autorizacion);
        tema = Datos.tema(10L, 4L, juegos);
        when(temas.findById(10L)).thenReturn(Optional.of(tema));
        when(categorias.obtenerPorId(1L)).thenReturn(juegos);
        when(temas.save(any(Tema.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void consultasDeTemasVisibles() {
        when(temas.findByBaneadoFalseOrderByFechaCreacionDesc()).thenReturn(List.of(tema));
        when(temas.findByCategoriaIdAndBaneadoFalseOrderByFechaCreacionDesc(1L)).thenReturn(List.of(tema));
        when(temas.findByTituloContainingIgnoreCaseAndBaneadoFalseOrderByFechaCreacionDesc("numero")).thenReturn(List.of(tema));
        when(temas.findByUsuarioIdAndBaneadoFalseOrderByFechaCreacionDesc(4L)).thenReturn(List.of(tema));

        assertThat(service.obtenerTodos()).extracting(TemaResponse::categoria).containsExactly("Juegos");
        assertThat(service.obtenerPorId(10L).titulo()).isEqualTo("Tema numero 10");
        assertThat(service.obtenerPorCategoria(1L)).hasSize(1);
        assertThat(service.buscarPorTitulo("numero")).hasSize(1);
        assertThat(service.obtenerPorUsuario(4L)).hasSize(1);
    }

    @Test
    void temaBaneadoOInexistenteNoSeEncuentra() {
        tema.setBaneado(true);
        assertThatThrownBy(() -> service.obtenerPorId(10L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.obtenerPorId(99L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void publicarUsaElAutorDelHeader() {
        TemaResponse creado = service.crear(new TemaRequest("Nuevo tema", "Contenido", 1L), 7L);
        assertThat(creado.usuarioId()).isEqualTo(7L);
        assertThat(creado.categoriaId()).isEqualTo(1L);
        assertThat(creado.fechaCreacion()).isNotNull();
        verify(autorizacion).validarUsuario(7L);
    }

    @Test
    void autorEditaYEliminaSuTema() {
        TemaResponse editado = service.actualizar(10L, new TemaRequest("Titulo editado", "Otro contenido", 1L), 4L);
        assertThat(editado.titulo()).isEqualTo("Titulo editado");
        service.eliminar(10L, 4L);
        verify(temas).delete(tema);
    }

    @Test
    void otroUsuarioNoPuedeModificarElTema() {
        doThrow(new AccesoDenegadoException("Solo el autor")).when(autorizacion).validarAutorOAdmin(3L, 4L, "tema");
        TemaRequest request = new TemaRequest("Titulo editado", "Otro contenido", 1L);
        assertThatThrownBy(() -> service.actualizar(10L, request, 3L)).isInstanceOf(AccesoDenegadoException.class);
        assertThatThrownBy(() -> service.eliminar(10L, 3L)).isInstanceOf(AccesoDenegadoException.class);
        verify(temas, never()).delete(any());
    }
}
