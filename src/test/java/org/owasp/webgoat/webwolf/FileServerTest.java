/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.webwolf.files.UploadedFile;
import org.owasp.webgoat.webwolf.files.UploadedFileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

@WebWolfDatabaseTest
class FileServerTest {

  private static final String USERNAME = "tweety";
  private static final Authentication AUTHENTICATION =
      new UsernamePasswordAuthenticationToken(USERNAME, "n/a");

  @Autowired private UploadedFileRepository repository;

  private MockMvc mockMvc;

  @BeforeEach
  void setupFileServer() {
    var fileServer = new FileServer(repository);
    ReflectionTestUtils.setField(fileServer, "server", "127.0.0.1");
    ReflectionTestUtils.setField(fileServer, "contextPath", "/WebWolf");
    ReflectionTestUtils.setField(fileServer, "port", 9090);

    // the view names ('files') are resolved by Thymeleaf at runtime, without a prefix/suffix the
    // standalone setup would forward '/files' onto itself and fail with a circular view path
    mockMvc =
        MockMvcBuilders.standaloneSetup(fileServer)
            .setViewResolvers(new InternalResourceViewResolver("/webwolf/templates/", ".html"))
            .build();
  }

  @Test
  void shouldIgnoreUploadWithoutContentAndStoreTheNextUpload() throws Exception {
    mockMvc
        .perform(multipart("/fileupload").file(emptyUpload()).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=Nothing+to+upload"));

    Assertions.assertThat(repository.count()).isZero();

    mockMvc
        .perform(multipart("/fileupload").file(testFile()).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=File+uploaded+successful"));

    Assertions.assertThat(storedContent(USERNAME, "test.txt")).isEqualTo("test");
  }

  @Test
  @DisplayName("An uploaded file is listed on the files page")
  void shouldListUploadedFile() throws Exception {
    mockMvc.perform(multipart("/fileupload").file(testFile()).principal(AUTHENTICATION));

    mockMvc
        .perform(get("/files").principal(AUTHENTICATION))
        .andExpect(status().isOk())
        .andExpect(view().name("files"))
        .andExpect(model().attribute("webwolf_url", "http://127.0.0.1:9090/WebWolf"))
        .andExpect(
            result -> {
              var files = (List<?>) result.getModelAndView().getModel().get("files");
              Assertions.assertThat(files).hasSize(1);
              Assertions.assertThat(files.get(0).toString())
                  .contains("test.txt")
                  .contains("files/%s/test.txt".formatted(USERNAME));
            });
  }

  @Test
  @DisplayName("The message of the upload we are redirected from is passed on to the files page")
  void shouldShowUploadMessageFromRedirect() throws Exception {
    mockMvc
        .perform(
            get("/files")
                .param("uploadSuccess", FileServer.UPLOAD_TOO_LARGE)
                .principal(AUTHENTICATION))
        .andExpect(status().isOk())
        .andExpect(model().attribute("uploadSuccess", FileServer.UPLOAD_TOO_LARGE))
        .andExpect(model().attribute("uploadFailed", true));

    mockMvc
        .perform(
            get("/files")
                .param("uploadSuccess", FileServer.UPLOAD_SUCCESSFUL)
                .principal(AUTHENTICATION))
        .andExpect(model().attribute("uploadFailed", false));

    // no message means no alert on the files page
    mockMvc
        .perform(get("/files").principal(AUTHENTICATION))
        .andExpect(model().attributeDoesNotExist("uploadSuccess", "uploadFailed"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"../x", "../../x", "/tmp/x", "..\\x", "..\\..\\x", "C:\\x", "a/b/x"})
  @DisplayName("Directories in the file name are dropped, the file is stored for the user")
  void shouldDropDirectoriesInName(String filename) throws Exception {
    mockMvc
        .perform(multipart("/fileupload").file(upload(filename)).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=File+uploaded+successful"));

    Assertions.assertThat(storedContent(USERNAME, "x")).isEqualTo("test");
    Assertions.assertThat(repository.count()).isOne();
  }

  @ParameterizedTest
  @ValueSource(strings = {".", "..", "../..", "x/..", "x\\..", "/", "\\", "x/"})
  @DisplayName("A file name without a file in it is rejected and nothing is written")
  void shouldRejectUploadWithoutFileName(String filename) throws Exception {
    mockMvc
        .perform(multipart("/fileupload").file(upload(filename)).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=Invalid+file+name"));

    Assertions.assertThat(repository.count()).isZero();
  }

  @Test
  @DisplayName("An upload of another user cannot be replaced")
  void shouldNotReplaceUploadOfOtherUser() throws Exception {
    store("bob", "notes.txt", "bob");

    mockMvc.perform(
        multipart("/fileupload").file(upload("../bob/notes.txt")).principal(AUTHENTICATION));

    Assertions.assertThat(storedContent("bob", "notes.txt")).isEqualTo("bob");
    Assertions.assertThat(storedContent(USERNAME, "notes.txt")).isEqualTo("test");
  }

  @Test
  @DisplayName("Uploading a file again replaces the earlier one")
  void shouldReplaceOwnUpload() throws Exception {
    store(USERNAME, "test.txt", "a longer, earlier version");

    mockMvc.perform(multipart("/fileupload").file(testFile()).principal(AUTHENTICATION));

    Assertions.assertThat(repository.count()).isOne();
    Assertions.assertThat(storedContent(USERNAME, "test.txt")).isEqualTo("test");
  }

  @Test
  @DisplayName("A file name which does not fit is rejected")
  void shouldRejectTooLongFileName() throws Exception {
    mockMvc
        .perform(multipart("/fileupload").file(upload("x".repeat(256))).principal(AUTHENTICATION))
        .andExpect(redirectedUrl("files?uploadSuccess=Invalid+file+name"));

    Assertions.assertThat(repository.count()).isZero();
  }

  @Test
  @DisplayName("Anyone with the link gets the file, with the content type of its extension")
  void shouldHostFile() throws Exception {
    store("bob", "attack.html", "<html></html>");
    store("bob", "unknown", "data");

    mockMvc
        .perform(get("/files/bob/attack.html"))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.TEXT_HTML))
        .andExpect(
            header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attack.html")))
        .andExpect(content().string("<html></html>"));
    mockMvc
        .perform(get("/files/bob/unknown").accept(MediaType.TEXT_HTML))
        .andExpect(status().isOk())
        .andExpect(content().string("data"));
    mockMvc.perform(get("/files/bob/missing.html")).andExpect(status().isNotFound());
    mockMvc.perform(get("/files/tweety/attack.html")).andExpect(status().isNotFound());
  }

  private void store(String username, String name, String content) {
    var file = new UploadedFile(username, name);
    file.replaceContent(content.getBytes(StandardCharsets.UTF_8));
    repository.saveAndFlush(file);
  }

  private String storedContent(String username, String name) {
    var file = repository.findByUsernameAndName(username, name).orElseThrow();
    return new String(file.getContent(), StandardCharsets.UTF_8);
  }

  private MockMultipartFile emptyUpload() {
    return new MockMultipartFile("file", "", "application/octet-stream", new byte[0]);
  }

  private MockMultipartFile testFile() {
    return upload("test.txt");
  }

  private MockMultipartFile upload(String filename) {
    return new MockMultipartFile(
        "file", filename, "text/plain", "test".getBytes(StandardCharsets.UTF_8));
  }
}
