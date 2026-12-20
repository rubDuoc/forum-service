package com.foro.forum_service;

import com.foro.forum_service.client.UsuarioClient;
import com.foro.forum_service.client.UsuarioClient.UsuarioRemoto;
import com.foro.forum_service.exception.AccesoDenegadoException;
import com.foro.forum_service.exception.ServicioNoDisponibleException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Comunicacion con user-service: se simula con un servidor HTTP local que responde 200, 404 o 500
class UsuarioClientTest {

    private HttpServer servidor;
    private UsuarioClient client;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/api/usuarios/", intercambio -> {
            String id = intercambio.getRequestURI().getPath().replace("/api/usuarios/", "");
            int status;
            String cuerpo;
            switch (id) {
                case "1" -> { status = 200; cuerpo = "{\"id\":1,\"username\":\"admin_foro\",\"rol\":\"ADMIN\",\"email\":\"a@b.cl\"}"; }
                case "4" -> { status = 200; cuerpo = "{\"id\":4,\"username\":\"juan_gamer\",\"rol\":\"USUARIO\"}"; }
                case "999" -> { status = 404; cuerpo = "{\"mensaje\":\"No existe\"}"; }
                default -> { status = 500; cuerpo = "{}"; }
            }
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(status, bytes.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(bytes);
            }
        });
        servidor.start();
        client = new UsuarioClient("http://localhost:" + servidor.getAddress().getPort());
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    @Test
    void obtieneElUsuarioYSuRolDesdeUserService() {
        UsuarioRemoto admin = client.obtenerUsuario(1L);
        assertThat(admin.username()).isEqualTo("admin_foro");
        assertThat(admin.esAdmin()).isTrue();
        assertThat(client.obtenerUsuario(4L).esAdmin()).isFalse();
    }

    @Test
    void usuarioInexistenteNoTienePermisos() {
        assertThatThrownBy(() -> client.obtenerUsuario(999L))
                .isInstanceOf(AccesoDenegadoException.class)
                .hasMessageContaining("999");
    }

    @Test
    void errorOCaidaDeUserServiceDaServicioNoDisponible() {
        assertThatThrownBy(() -> client.obtenerUsuario(5L)).isInstanceOf(ServicioNoDisponibleException.class);
        servidor.stop(0);
        assertThatThrownBy(() -> client.obtenerUsuario(1L)).isInstanceOf(ServicioNoDisponibleException.class);
    }
}
