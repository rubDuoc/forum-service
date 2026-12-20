package com.foro.forum_service;

import com.foro.forum_service.dto.ComentarioRequest;
import com.foro.forum_service.dto.ComentarioResponse;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.RecursoNoEncontradoException;
import com.foro.forum_service.model.Comentario;
import com.foro.forum_service.model.Tema;
import com.foro.forum_service.repository.ComentarioRepository;
import com.foro.forum_service.repository.TemaRepository;
import com.foro.forum_service.service.AutorizacionService;
import com.foro.forum_service.service.ComentarioServiceImpl;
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

// Comentarios: se publican en temas visibles y solo el autor o un ADMIN los modifica
class ComentarioServiceTest {

    private ComentarioRepository comentarios;
    private TemaRepository temas;
    private AutorizacionService autorizacion;
    private ComentarioServiceImpl service;
    private Tema tema;
    private Comentario comentario;

    @BeforeEach
    void preparar() {
        comentarios = mock(ComentarioRepository.class);
        temas = mock(TemaRepository.class);
        autorizacion = mock(AutorizacionService.class);
        service = new ComentarioServiceImpl(comentarios, temas, autorizacion);
        tema = Datos.tema(10L, 4L, Datos.categoria(1L, "Juegos"));
        comentario = Datos.comentario(20L, 3L, tema);
        when(temas.findById(10L)).thenReturn(Optional.of(tema));
        when(comentarios.findById(20L)).thenReturn(Optional.of(comentario));
        when(comentarios.save(any(Comentario.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void consultasDeComentariosVisibles() {
        when(comentarios.findByBaneadoFalse()).thenReturn(List.of(comentario));
        when(comentarios.findByTemaIdAndBaneadoFalseOrderByFechaCreacionAsc(10L)).thenReturn(List.of(comentario));
        when(comentarios.findByUsuarioIdAndBaneadoFalseOrderByFechaCreacionDesc(3L)).thenReturn(List.of(comentario));

        assertThat(service.obtenerTodos()).extracting(ComentarioResponse::temaId).containsExactly(10L);
        assertThat(service.obtenerPorId(20L).contenido()).isEqualTo("Comentario 20");
        assertThat(service.obtenerPorTema(10L)).hasSize(1);
        assertThat(service.obtenerPorUsuario(3L)).hasSize(1);
    }

    @Test
    void comentarioOTemaBaneadoNoSeEncuentra() {
        comentario.setBaneado(true);
        assertThatThrownBy(() -> service.obtenerPorId(20L)).isInstanceOf(RecursoNoEncontradoException.class);
        tema.setBaneado(true);
        assertThatThrownBy(() -> service.obtenerPorTema(10L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.comentar(10L, new ComentarioRequest("Hola"), 3L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void comentarEnUnTemaVisible() {
        ComentarioResponse creado = service.comentar(10L, new ComentarioRequest("Buen tema"), 5L);
        assertThat(creado.usuarioId()).isEqualTo(5L);
        assertThat(creado.contenido()).isEqualTo("Buen tema");
        verify(autorizacion).validarUsuario(5L);
    }

    @Test
    void autorEditaYEliminaSuComentario() {
        assertThat(service.actualizar(20L, new ComentarioRequest("Editado"), 3L).contenido()).isEqualTo("Editado");
        service.eliminar(20L, 3L);
        verify(comentarios).delete(comentario);
    }

    @Test
    void otroUsuarioNoModificaElComentario() {
        doThrow(new AccesoDenegadoException("Solo el autor")).when(autorizacion).validarAutorOAdmin(4L, 3L, "comentario");
        ComentarioRequest request = new ComentarioRequest("Editado");
        assertThatThrownBy(() -> service.actualizar(20L, request, 4L)).isInstanceOf(AccesoDenegadoException.class);
        assertThatThrownBy(() -> service.eliminar(20L, 4L)).isInstanceOf(AccesoDenegadoException.class);
        verify(comentarios, never()).delete(any());
    }
}
