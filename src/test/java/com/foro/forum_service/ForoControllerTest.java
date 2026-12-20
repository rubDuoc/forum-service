package com.foro.forum_service;

import com.foro.forum_service.controller.CategoriaController;
import com.foro.forum_service.controller.ComentarioController;
import com.foro.forum_service.controller.TemaController;
import com.foro.forum_service.dto.CategoriaRequest;
import com.foro.forum_service.dto.CategoriaResumen;
import com.foro.forum_service.dto.ComentarioRequest;
import com.foro.forum_service.dto.ComentarioResponse;
import com.foro.forum_service.dto.ModeracionRequest;
import com.foro.forum_service.dto.ModeracionResponse;
import com.foro.forum_service.dto.TemaRequest;
import com.foro.forum_service.dto.TemaResponse;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.ConflictoException;
import com.foro.forum_service.exception.RecursoNoEncontradoException;
import com.foro.forum_service.exception.ServicioNoDisponibleException;
import com.foro.forum_service.model.Categoria;
import com.foro.forum_service.service.CategoriaService;
import com.foro.forum_service.service.ComentarioService;
import com.foro.forum_service.service.ModeracionContenidoService;
import com.foro.forum_service.service.TemaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Capa web del foro sin base de datos: servicios mock, cada endpoint y cada respuesta de error
@WebMvcTest({CategoriaController.class, TemaController.class, ComentarioController.class})
@TestPropertySource(properties = "cors.origenes-permitidos=http://localhost:4200")
class ForoControllerTest {

    private static final String ACTOR = "X-Usuario-Id";
    private static final String JSON_TEMA = "{\"titulo\":\"Mejor juego 2026\",\"contenido\":\"Opinen\",\"categoriaId\":1}";
    private static final String JSON_COMENTARIO = "{\"contenido\":\"Buen tema\"}";
    private static final String JSON_BANEO = "{\"baneado\":true,\"motivo\":\"Spam\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategoriaService categoriaService;
    @MockitoBean
    private TemaService temaService;
    @MockitoBean
    private ComentarioService comentarioService;
    @MockitoBean
    private ModeracionContenidoService moderacionService;

    private final Categoria juegos = Datos.categoria(1L, "Juegos");
    private final TemaResponse tema = TemaResponse.from(Datos.tema(10L, 4L, juegos));
    private final ComentarioResponse comentario = ComentarioResponse.from(Datos.comentario(20L, 3L, Datos.tema(10L, 4L, juegos)));

    @Test
    void endpointsDeCategorias() throws Exception {
        when(categoriaService.obtenerTodas()).thenReturn(List.of(juegos));
        when(categoriaService.obtenerPorId(1L)).thenReturn(juegos);
        when(categoriaService.resumen()).thenReturn(List.of(new CategoriaResumen(1L, "Juegos", 2L)));
        when(categoriaService.crear(any(CategoriaRequest.class), eq(1L))).thenReturn(juegos);
        when(categoriaService.actualizar(eq(1L), any(CategoriaRequest.class), eq(1L))).thenReturn(juegos);

        mvc.perform(get("/api/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Juegos"));
        mvc.perform(get("/api/categorias/1")).andExpect(status().isOk());
        mvc.perform(get("/api/categorias/resumen")).andExpect(status().isOk()).andExpect(jsonPath("$[0].cantidadTemas").value(2));
        mvc.perform(post("/api/categorias").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Juegos\"}")).andExpect(status().isCreated());
        mvc.perform(put("/api/categorias/1").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Juegos\"}")).andExpect(status().isOk());
        mvc.perform(delete("/api/categorias/1").header(ACTOR, "1")).andExpect(status().isNoContent());
        verify(categoriaService).eliminar(1L, 1L);
    }

    @Test
    void endpointsDeTemas() throws Exception {
        when(temaService.obtenerTodos()).thenReturn(List.of(tema));
        when(temaService.obtenerPorId(10L)).thenReturn(tema);
        when(temaService.obtenerPorCategoria(1L)).thenReturn(List.of(tema));
        when(temaService.buscarPorTitulo("numero")).thenReturn(List.of(tema));
        when(temaService.obtenerPorUsuario(4L)).thenReturn(List.of(tema));
        when(temaService.crear(any(TemaRequest.class), eq(4L))).thenReturn(tema);
        when(temaService.actualizar(eq(10L), any(TemaRequest.class), eq(4L))).thenReturn(tema);

        mvc.perform(get("/api/temas")).andExpect(status().isOk()).andExpect(jsonPath("$[0].categoria").value("Juegos"));
        mvc.perform(get("/api/temas/10")).andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").value(4));
        mvc.perform(get("/api/temas/categoria/1")).andExpect(status().isOk());
        mvc.perform(get("/api/temas/buscar").param("titulo", "numero")).andExpect(status().isOk());
        mvc.perform(get("/api/temas/usuario/4")).andExpect(status().isOk());
        mvc.perform(post("/api/temas").header(ACTOR, "4").contentType(MediaType.APPLICATION_JSON).content(JSON_TEMA))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/temas/10").header(ACTOR, "4").contentType(MediaType.APPLICATION_JSON).content(JSON_TEMA))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/temas/10").header(ACTOR, "4")).andExpect(status().isNoContent());
        verify(temaService).eliminar(10L, 4L);
    }

    @Test
    void comentariosDeUnTema() throws Exception {
        when(comentarioService.obtenerPorTema(10L)).thenReturn(List.of(comentario));
        when(comentarioService.comentar(eq(10L), any(ComentarioRequest.class), eq(3L))).thenReturn(comentario);

        mvc.perform(get("/api/temas/10/comentarios")).andExpect(status().isOk()).andExpect(jsonPath("$[0].temaId").value(10));
        mvc.perform(post("/api/temas/10/comentarios").header(ACTOR, "3").contentType(MediaType.APPLICATION_JSON)
                .content(JSON_COMENTARIO)).andExpect(status().isCreated());
    }

    @Test
    void endpointsDeComentarios() throws Exception {
        when(comentarioService.obtenerTodos()).thenReturn(List.of(comentario));
        when(comentarioService.obtenerPorId(20L)).thenReturn(comentario);
        when(comentarioService.obtenerPorUsuario(3L)).thenReturn(List.of(comentario));
        when(comentarioService.actualizar(eq(20L), any(ComentarioRequest.class), eq(3L))).thenReturn(comentario);

        mvc.perform(get("/api/comentarios")).andExpect(status().isOk());
        mvc.perform(get("/api/comentarios/20")).andExpect(status().isOk()).andExpect(jsonPath("$.contenido").value("Comentario 20"));
        mvc.perform(get("/api/comentarios/usuario/3")).andExpect(status().isOk());
        mvc.perform(put("/api/comentarios/20").header(ACTOR, "3").contentType(MediaType.APPLICATION_JSON).content(JSON_COMENTARIO))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/comentarios/20").header(ACTOR, "3")).andExpect(status().isNoContent());
        verify(comentarioService).eliminar(20L, 3L);
    }

    @Test
    void moderacionDeTemasYComentarios() throws Exception {
        when(moderacionService.moderarTema(eq(10L), any(ModeracionRequest.class), eq(1L)))
                .thenReturn(ModeracionResponse.builder().tipo("TEMA").id(10L).baneado(true).motivo("Spam").build());
        when(moderacionService.moderarComentario(eq(20L), any(ModeracionRequest.class), eq(1L)))
                .thenReturn(ModeracionResponse.builder().tipo("COMENTARIO").id(20L).baneado(true).motivo("Spam").build());

        mvc.perform(patch("/api/temas/10/moderacion").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON).content(JSON_BANEO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("TEMA"));
        mvc.perform(patch("/api/comentarios/20/moderacion").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON).content(JSON_BANEO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.baneado").value(true));
    }

    @Test
    void erroresDeNegocioSeTraducenAlCodigoHttp() throws Exception {
        when(temaService.obtenerPorId(99L)).thenThrow(new RecursoNoEncontradoException("No existe un tema con id 99"));
        when(categoriaService.crear(any(CategoriaRequest.class), eq(1L))).thenThrow(new ConflictoException("Ya existe"));
        doThrow(new AccesoDenegadoException("Solo el autor")).when(temaService).eliminar(10L, 3L);
        when(temaService.crear(any(TemaRequest.class), eq(4L))).thenThrow(new ServicioNoDisponibleException("Sin user-service"));

        mvc.perform(get("/api/temas/99")).andExpect(status().isNotFound()).andExpect(jsonPath("$.mensaje").value("No existe un tema con id 99"));
        mvc.perform(post("/api/categorias").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Juegos\"}")).andExpect(status().isConflict());
        mvc.perform(delete("/api/temas/10").header(ACTOR, "3")).andExpect(status().isForbidden());
        mvc.perform(post("/api/temas").header(ACTOR, "4").contentType(MediaType.APPLICATION_JSON).content(JSON_TEMA))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void validacionesYSolicitudesMalFormadas() throws Exception {
        mvc.perform(post("/api/temas").header(ACTOR, "4").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"abc\",\"contenido\":\"\",\"categoriaId\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.titulo").value("El titulo debe tener entre 5 y 150 caracteres"))
                .andExpect(jsonPath("$.detalles.categoriaId").exists());
        mvc.perform(patch("/api/temas/10/moderacion").header(ACTOR, "1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.baneado").exists());
        mvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content(JSON_TEMA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el header X-Usuario-Id"));
        mvc.perform(get("/api/temas/buscar")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parametro titulo"));
        mvc.perform(get("/api/temas/abc")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/temas").header(ACTOR, "4").contentType(MediaType.APPLICATION_JSON).content("{roto"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void errorInesperadoNoExponeDetalles() throws Exception {
        when(comentarioService.obtenerTodos()).thenThrow(new IllegalStateException("detalle interno"));
        mvc.perform(get("/api/comentarios")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrio un error interno"));
    }

    @Test
    void corsPermiteSoloElFrontendConfigurado() throws Exception {
        mvc.perform(get("/api/temas").header("Origin", "http://localhost:4200"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(get("/api/temas").header("Origin", "http://malicioso.com")).andExpect(status().isForbidden());
    }
}
