package com.foro.forum_service;

import com.foro.forum_service.dto.ModeracionRequest;
import com.foro.forum_service.dto.ModeracionResponse;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.RecursoNoEncontradoException;
import com.foro.forum_service.model.Comentario;
import com.foro.forum_service.model.Tema;
import com.foro.forum_service.repository.ComentarioRepository;
import com.foro.forum_service.repository.TemaRepository;
import com.foro.forum_service.service.AutorizacionService;
import com.foro.forum_service.service.ModeracionContenidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Baneo y desbaneo de contenido: solo ADMIN, y al desbanear se borra el motivo
class ModeracionContenidoServiceTest {

    private TemaRepository temas;
    private ComentarioRepository comentarios;
    private ModeracionContenidoService service;
    private Tema tema;
    private Comentario comentario;

    @BeforeEach
    void preparar() {
        temas = mock(TemaRepository.class);
        comentarios = mock(ComentarioRepository.class);
        AutorizacionService autorizacion = mock(AutorizacionService.class);
        doThrow(new AccesoDenegadoException("Esta operacion requiere rol ADMIN")).when(autorizacion).validarAdmin(4L);
        service = new ModeracionContenidoService(temas, comentarios, autorizacion);
        tema = Datos.tema(10L, 4L, Datos.categoria(1L, "Juegos"));
        comentario = Datos.comentario(20L, 3L, tema);
        when(temas.findById(10L)).thenReturn(Optional.of(tema));
        when(comentarios.findById(20L)).thenReturn(Optional.of(comentario));
    }

    @Test
    void adminBaneaYDesbaneaUnTema() {
        ModeracionResponse baneado = service.moderarTema(10L, new ModeracionRequest(true, "Spam"), 1L);
        assertThat(baneado.tipo()).isEqualTo("TEMA");
        assertThat(baneado.baneado()).isTrue();
        assertThat(tema.getMotivoBaneo()).isEqualTo("Spam");

        ModeracionResponse desbaneado = service.moderarTema(10L, new ModeracionRequest(false, "ignorado"), 1L);
        assertThat(desbaneado.baneado()).isFalse();
        assertThat(desbaneado.motivo()).isNull();
    }

    @Test
    void adminBaneaYDesbaneaUnComentario() {
        ModeracionResponse baneado = service.moderarComentario(20L, new ModeracionRequest(true, "Ofensivo"), 1L);
        assertThat(baneado.tipo()).isEqualTo("COMENTARIO");
        assertThat(comentario.isBaneado()).isTrue();
        assertThat(comentario.getMotivoBaneo()).isEqualTo("Ofensivo");

        service.moderarComentario(20L, new ModeracionRequest(false, null), 1L);
        assertThat(comentario.isBaneado()).isFalse();
        assertThat(comentario.getMotivoBaneo()).isNull();
    }

    @Test
    void contenidoInexistenteOUsuarioSinRol() {
        ModeracionRequest request = new ModeracionRequest(true, "Spam");
        assertThatThrownBy(() -> service.moderarTema(99L, request, 1L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.moderarComentario(99L, request, 1L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.moderarTema(10L, request, 4L)).isInstanceOf(AccesoDenegadoException.class);
        assertThat(tema.isBaneado()).isFalse();
    }
}
