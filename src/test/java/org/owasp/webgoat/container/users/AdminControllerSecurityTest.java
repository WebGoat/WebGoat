/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.WebGoat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Negative security tests (SSDF PW.8.2) for the {@code /service/admin} endpoints of {@link
 * AdminController}.
 *
 * <p>Unlike {@link AdminControllerTest}, which uses a standalone MockMvc without filters, these
 * tests load the full WebGoat context and apply the real Spring Security filter chain, so they
 * fail if the corresponding control is removed:
 *
 * <ul>
 *   <li>Authorization: {@code WebSecurityConfig} rule for {@code /service/admin/**} plus
 *       {@code @PreAuthorize("hasAuthority('WEBGOAT_ADMIN')")}.
 *   <li>Authentication: {@code anyRequest().authenticated()} and {@code
 *       AjaxAuthenticationEntryPoint}.
 *   <li>Input validation: {@code @Pattern(regexp = USERNAME_PATTERN)} on the path variable.
 *   <li>Error handling: the {@code @ExceptionHandler} methods in {@link AdminController}.
 * </ul>
 */
@SpringBootTest(classes = WebGoat.class)
@TestPropertySource(
    locations = {
      "classpath:/application-webgoat.properties",
      "classpath:/application-webgoat-test.properties"
    })
class AdminControllerSecurityTest {

  private static final WebGoatUser ALUMNO_A =
      new WebGoatUser("alumno-a", "password", WebGoatUser.ROLE_USER);
  private static final WebGoatUser ADMIN =
      new WebGoatUser("admin-test", "password", WebGoatUser.ROLE_ADMIN);
  private static final String OTRO_USUARIO = "alumno-b";

  @Autowired private WebApplicationContext wac;
  @MockitoSpyBean private UserService userService;
  @MockitoBean private ClientRegistrationRepository clientRegistrationRepository;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(wac).apply(springSecurity()).build();
  }

  // ── Control de referencia: el administrador sí accede ─────────────────────

  /** Sanity check: proves the 403s below come from authorization, not from a broken setup. */
  @Test
  void adminPuedeListarUsuarios() throws Exception {
    mockMvc.perform(get("/service/admin/users").with(user(ADMIN))).andExpect(status().isOk());
  }

  // ── Autorización (checklist 12, 103) ────────────────────────────────────────

  @Test
  void usuarioSinRolAdminNoPuedeListarUsuarios() throws Exception {
    mockMvc
        .perform(get("/service/admin/users").with(user(ALUMNO_A)))
        .andExpect(status().isForbidden());
  }

  @Test
  void usuarioANoPuedeConsultarProgresoDeUsuarioB() throws Exception {
    mockMvc
        .perform(get("/service/admin/users/{username}", OTRO_USUARIO).with(user(ALUMNO_A)))
        .andExpect(status().isForbidden());
  }

  @Test
  void usuarioANoPuedeRestablecerContrasenaDeUsuarioB() throws Exception {
    mockMvc
        .perform(
            post("/service/admin/users/{username}/reset-password", OTRO_USUARIO)
                .with(user(ALUMNO_A)))
        .andExpect(status().isForbidden());

    verify(userService, never()).resetPassword(anyString(), anyString());
  }

  // ── Autenticación y sesión (checklist 10, 132) ──────────────────────────────

  @Test
  void peticionAjaxSinSesionEsRechazadaCon401() throws Exception {
    mockMvc
        .perform(get("/service/admin/users").header("X-Requested-With", "XMLHttpRequest"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void navegacionSinSesionRedirigeAlLogin() throws Exception {
    mockMvc
        .perform(get("/service/admin/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
  }

  /** HTTP Basic is not an enabled login mechanism: valid-looking credentials must be ignored. */
  @Test
  void credencialesBasicNoSustituyenLaSesion() throws Exception {
    mockMvc
        .perform(
            post("/service/admin/users/{username}/reset-password", OTRO_USUARIO)
                .with(httpBasic("webgoat-admin", "webgoat"))
                .header("X-Requested-With", "XMLHttpRequest"))
        .andExpect(status().isUnauthorized());

    verify(userService, never()).resetPassword(anyString(), anyString());
  }

  // ── Validación de entradas (checklist 134) ──────────────────────────────────

  @ParameterizedTest
  @ValueSource(
      strings = {
        "' OR '1'='1",
        "<img src=x onerror=alert(1)>",
        "usuario con espacios",
        "admin;DROP TABLE users",
        "ñandú"
      })
  void usernameMaliciosoOInvalidoEsRechazado(String username) throws Exception {
    mockMvc
        .perform(
            post("/service/admin/users/{username}/reset-password", username).with(user(ADMIN)))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(not(containsString(username))));

    verify(userService, never()).resetPassword(anyString(), anyString());
  }

  @Test
  void usernameDemasiadoLargoEsRechazado() throws Exception {
    mockMvc
        .perform(get("/service/admin/users/{username}", "a".repeat(256)).with(user(ADMIN)))
        .andExpect(status().isBadRequest());
  }

  /** Sanity check: a well-formed but unknown username passes validation and yields 404. */
  @Test
  void usernameValidoPasaLaValidacion() throws Exception {
    mockMvc
        .perform(get("/service/admin/users/{username}", "usuario-inexistente").with(user(ADMIN)))
        .andExpect(status().isNotFound());
  }

  // ── Manejo de errores (checklist 105) ───────────────────────────────────────

  @Test
  void errorInternoNoExponeDetalles() throws Exception {
    doThrow(new IllegalStateException("fallo en BD: jdbc:hsqldb:file:/secret/path"))
        .when(userService)
        .getAllUsers();

    mockMvc
        .perform(get("/service/admin/users").with(user(ADMIN)))
        .andExpect(status().isInternalServerError())
        .andExpect(content().string(not(containsString("IllegalStateException"))))
        .andExpect(content().string(not(containsString("fallo en BD"))))
        .andExpect(content().string(not(containsString("jdbc:"))))
        .andExpect(content().string(not(containsString("at org.owasp"))));
  }
}
