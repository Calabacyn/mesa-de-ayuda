package com.calabacyn.mesadeayuda.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Recorre la API completa contra una base H2 con los datos de demostración:
 * login, permisos por rol, ciclo de vida del ticket y plazos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.seed-demo=true")
class TicketFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"demo1234\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    @Test
    void sinTokenNoHayAcceso() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void contrasenaIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"agente@demo.com\",\"password\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email o contraseña incorrectos"));
    }

    @Test
    void elUsuarioSoloVeSusTicketsYElAgenteVeTodos() throws Exception {
        String user = login("usuario@demo.com");
        String agent = login("agente@demo.com");

        mvc.perform(auth(get("/api/tickets"), user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].requester.email", everyItem(is("usuario@demo.com"))));

        mvc.perform(auth(get("/api/tickets"), agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(30)));
    }

    @Test
    void elUsuarioNoPuedeVerTicketsAjenosNiElTablero() throws Exception {
        String user = login("usuario@demo.com");
        String diego = login("diego@demo.com");
        String created = mvc.perform(auth(post("/api/tickets"), diego).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Ticket de Diego\",\"description\":\"x\",\"category\":\"OTHER\",\"priority\":\"LOW\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(created, "$.id");

        mvc.perform(auth(get("/api/tickets/" + id), user)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/dashboard"), user)).andExpect(status().isForbidden());
    }

    @Test
    void cicloCompletoDeUnTicket() throws Exception {
        String user = login("usuario@demo.com");
        String agent = login("agente@demo.com");

        // 1. El usuario abre un ticket crítico
        String created = mvc.perform(auth(post("/api/tickets"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No funciona el ERP\",\"description\":\"Error 500 al entrar\",\"category\":\"SOFTWARE\",\"priority\":\"CRITICAL\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.firstResponseSla.status").value("ON_TRACK"))
                .andReturn().getResponse().getContentAsString();
        String url = "/api/tickets/" + JsonPath.read(created, "$.id");

        // 2. El agente lo toma: queda asignado y en curso
        mvc.perform(auth(post(url + "/assign"), agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.email").value("agente@demo.com"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // 3. Nota interna: no cuenta como respuesta y el usuario no la ve
        mvc.perform(auth(post(url + "/comments"), agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Revisar logs del servidor\",\"internal\":true}"))
                .andExpect(status().isCreated());
        mvc.perform(auth(get(url), user))
                .andExpect(jsonPath("$.comments.length()", is(0)))
                .andExpect(jsonPath("$.ticket.firstResponseSla.status").value("ON_TRACK"));

        // 4. Respuesta pública: cumple el plazo de primera respuesta
        mvc.perform(auth(post(url + "/comments"), agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"¿Desde qué equipo te pasa?\",\"internal\":false}"))
                .andExpect(status().isCreated());
        mvc.perform(auth(patch(url), agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"WAITING_USER\"}"))
                .andExpect(jsonPath("$.firstResponseSla.status").value("MET"));

        // 5. El usuario responde y el ticket vuelve a la cola
        mvc.perform(auth(post(url + "/comments"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Desde la PC de recepción\",\"internal\":false}"))
                .andExpect(status().isCreated());
        mvc.perform(auth(get(url), user))
                .andExpect(jsonPath("$.ticket.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.comments.length()", is(2)));

        // 6. El usuario no puede dejar notas internas ni cambiar la prioridad
        mvc.perform(auth(post(url + "/comments"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"x\",\"internal\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(auth(patch(url), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"LOW\"}"))
                .andExpect(status().isForbidden());

        // 7. El agente lo resuelve y el usuario confirma cerrándolo
        mvc.perform(auth(patch(url), agent).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(jsonPath("$.resolutionSla.status").value("MET"));
        mvc.perform(auth(patch(url), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // 8. Cerrado: no admite más comentarios y el historial registró todo
        mvc.perform(auth(post(url + "/comments"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"gracias\",\"internal\":false}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(get(url), agent))
                .andExpect(jsonPath("$.events[*].newValue",
                        hasItems("OPEN", "IN_PROGRESS", "WAITING_USER", "RESOLVED", "CLOSED")))
                .andExpect(jsonPath("$.allowedTransitions.length()", is(0)));
    }

    @Test
    void transicionNoPermitidaDevuelve422() throws Exception {
        String agent = login("agente@demo.com");
        String user = login("usuario@demo.com");
        String created = mvc.perform(auth(post("/api/tickets"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"description\":\"d\",\"category\":\"OTHER\",\"priority\":\"LOW\"}"))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(auth(patch("/api/tickets/" + JsonPath.read(created, "$.id")), agent)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"WAITING_USER\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void validaLosCamposObligatorios() throws Exception {
        String user = login("usuario@demo.com");
        mvc.perform(auth(post("/api/tickets"), user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"description\":\"d\",\"category\":\"OTHER\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elTableroMuestraLosIndicadores() throws Exception {
        String agent = login("agente@demo.com");
        mvc.perform(auth(get("/api/dashboard"), agent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breachedActive", greaterThan(0)))
                .andExpect(jsonPath("$.avgFirstResponseMinutes", notNullValue()))
                .andExpect(jsonPath("$.activeByCategory.SOFTWARE", greaterThan(0)));
        mvc.perform(auth(get("/api/tickets?breachedOnly=true"), agent))
                .andExpect(jsonPath("$.length()", greaterThan(0)));
    }
}
