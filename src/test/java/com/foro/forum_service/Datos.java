package com.foro.forum_service;

import com.foro.forum_service.model.Categoria;
import com.foro.forum_service.model.Comentario;
import com.foro.forum_service.model.Tema;

import java.time.LocalDateTime;

// Datos de prueba compartidos por los tests de servicios
final class Datos {

    static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private Datos() {
    }

    static Categoria categoria(Long id, String nombre) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNombre(nombre);
        categoria.setDescripcion("Descripcion de " + nombre);
        return categoria;
    }

    static Tema tema(Long id, Long autorId, Categoria categoria) {
        Tema tema = new Tema();
        tema.setId(id);
        tema.setTitulo("Tema numero " + id);
        tema.setContenido("Contenido del tema " + id);
        tema.setUsuarioId(autorId);
        tema.setCategoria(categoria);
        tema.setFechaCreacion(FECHA);
        return tema;
    }

    static Comentario comentario(Long id, Long autorId, Tema tema) {
        Comentario comentario = new Comentario();
        comentario.setId(id);
        comentario.setContenido("Comentario " + id);
        comentario.setUsuarioId(autorId);
        comentario.setTema(tema);
        comentario.setFechaCreacion(FECHA);
        return comentario;
    }
}
