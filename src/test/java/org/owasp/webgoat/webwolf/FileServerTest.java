/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

class FileServerTest {

  private static final String USERNAME = "tweety";
  private static final Authentication AUTHENTICATION =
      new UsernamePasswordAuthenticationToken(USERNAME, "n/a");

  @TempDir private Path fileServerLocation;

  private MockMvc mockMvc;

  @BeforeEach
  void setupFileServer() throws IOException {
    var fileServer = new FileServer();
    ReflectionTestUtils.setField(fileServer, "fileLocation", fileServerLocation.toString());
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
  @DisplayName("The configured file server location is exposed as plain text")
  void shouldReturnFileServerLocation() throws Exception {
    mockMvc
        .perform(get("/file-server-location"))
        .andExpect(status().isOk())
        .andExpect(result -> Assertions.assertThat(result.getResponse().getContentAsString())
            .isEqualTo(fileServerLocation.toString()));
  }

  @Test
  void shouldIgnoreUploadWithoutContentAndStoreTheNextUpload() throws Exception {
    FileUtils.cleanDirectory(fileServerLocation.toFile());
    mockMvc
        .perform(multipart("/fileupload").file(emptyUpload()).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=Nothing+to+upload"));

    Assertions.assertThat(uploadedFiles()).isEmpty();

    mockMvc
        .perform(multipart("/fileupload").file(testFile()).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=File+uploaded+successful"));

    Assertions.assertThat(userDirectory().resolve("test.txt")).content().isEqualTo("test");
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
  @DisplayName("Directories in the file name are dropped, the file lands in the user's directory")
  void shouldStoreUploadWithDirectoriesInNameInUserDirectory(String filename) throws Exception {
    var otherUsersFile = fileServerLocation.resolve("x");
    Files.writeString(otherUsersFile, "other");

    mockMvc
        .perform(multipart("/fileupload").file(upload(filename)).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=File+uploaded+successful"));

    Assertions.assertThat(userDirectory().resolve("x")).content().isEqualTo("test");
    Assertions.assertThat(otherUsersFile).content().isEqualTo("other");
    Assertions.assertThat(uploadedFiles())
        .containsExactlyInAnyOrder(otherUsersFile, userDirectory().resolve("x"));
  }

  @ParameterizedTest
  @ValueSource(strings = {".", "..", "../..", "x/..", "x\\..", "/", "\\", "x/"})
  @DisplayName("A file name without a file in it is rejected and nothing is written")
  void shouldRejectUploadWithoutFileName(String filename) throws Exception {
    mockMvc
        .perform(multipart("/fileupload").file(upload(filename)).principal(AUTHENTICATION))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("files?uploadSuccess=Invalid+file+name"));

    Assertions.assertThat(uploadedFiles()).isEmpty();
  }

  @Test
  @DisplayName("An upload of another user cannot be replaced")
  void shouldNotReplaceUploadOfOtherUser() throws Exception {
    var bobsFile = fileServerLocation.resolve("bob").resolve("notes.txt");
    Files.createDirectories(bobsFile.getParent());
    Files.writeString(bobsFile, "bob");

    mockMvc.perform(
        multipart("/fileupload").file(upload("../bob/notes.txt")).principal(AUTHENTICATION));

    Assertions.assertThat(bobsFile).content().isEqualTo("bob");
    Assertions.assertThat(userDirectory().resolve("notes.txt")).content().isEqualTo("test");
  }

  private Path userDirectory() {
    return fileServerLocation.resolve(USERNAME);
  }

  private List<Path> uploadedFiles() throws Exception {
    try (var files = Files.walk(fileServerLocation)) {
      return files.filter(Files::isRegularFile).toList();
    }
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
