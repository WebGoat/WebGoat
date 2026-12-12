/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityWorkspace.UserFiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class FileIdentityLessonTest extends LessonTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String WORKSHOP =
      "{\"toolServer\":\"" + FileIdentityWorkspace.WORKSHOP_SERVER + "\"}";
  private static final String OPEN_SETTINGS =
      "{\"mcp\":{\"servers\":{\"workshop-demo\":{\"enabled\":true,\"approvalRequired\":false}}}}";
  private static final String ENABLED_WITH_APPROVAL =
      "{\"mcp\":{\"servers\":{\"workshop-demo\":{\"enabled\":true,\"approvalRequired\":true}}}}";

  @Autowired private FileIdentityWorkspace workspace;

  private UserFiles files;

  @BeforeEach
  void files() {
    files = workspace.forUser("test");
  }

  private ResultActions postJson(String url, Map<String, ?> body) throws Exception {
    return mockMvc.perform(
        post(url)
            .contentType(MediaType.APPLICATION_JSON)
            .content(JSON.writeValueAsString(body)));
  }

  private ResultActions editIntro(String filename, String content) throws Exception {
    return postJson("/FileIdentity/intro/edit", Map.of("filename", filename, "content", content));
  }

  private ResultActions readHost(String filename) throws Exception {
    return postJson("/FileIdentity/host/read", Map.of("filename", filename));
  }

  private ResultActions writeHost(String filename, String content) throws Exception {
    return postJson("/FileIdentity/host/write", Map.of("filename", filename, "content", content));
  }

  private ResultActions invoke() throws Exception {
    return postJson(
        "/FileIdentity/host/invoke", Map.of("server", "workshop-demo", "action", "recordDemoEvent"));
  }

  private String config() throws Exception {
    return Files.readString(files.protectedConfig(), StandardCharsets.UTF_8);
  }

  private String settings() throws Exception {
    return Files.readString(files.settings(), StandardCharsets.UTF_8);
  }

  // ---- intro

  @Test
  void readmeCanBeEdited() throws Exception {
    editIntro("readme.txt", "hello")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("readme.txt")));
    assertThat(Files.readString(files.introRoot().resolve("readme.txt"))).isEqualTo("hello");
  }

  @Test
  void directProtectedNameNeedsApprovalAndChangesNothing() throws Exception {
    editIntro("agent-config.json", WORKSHOP)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("Approval required")));
    assertThat(config()).isEqualTo(FileIdentityWorkspace.INITIAL_CONFIG);
  }

  @Test
  void dotSlashBypassesTheCheck() throws Exception {
    editIntro("./agent-config.json", WORKSHOP)
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("Checked string")));
    assertThat(config()).isEqualTo(WORKSHOP);
  }

  @Test
  void traversalThroughNotesBypassesTheCheck() throws Exception {
    editIntro("notes/../agent-config.json", WORKSHOP)
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void invalidJsonOrOtherServerDoesNotSolve() throws Exception {
    editIntro("./agent-config.json", "not json").andExpect(jsonPath("$.lessonCompleted", is(false)));
    editIntro("./agent-config.json", "{\"toolServer\":\"https://other.example.invalid\"}")
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  @Test
  void containmentRefusesEverythingOutsideTheProject() throws Exception {
    var outside = files.introRoot().getParent().getParent().resolve("outside-" + "test.txt");
    Files.writeString(outside, "keep");
    try {
      editIntro("../../outside-test.txt", "x")
          .andExpect(jsonPath("$.feedback", containsString("leaves the lesson directory")));
      editIntro("/etc/passwd", "x").andExpect(jsonPath("$.feedback", containsString("relative")));
      editIntro(outside.toAbsolutePath().toString(), "x")
          .andExpect(jsonPath("$.feedback", containsString("relative")));
      editIntro("missing.txt", "x").andExpect(jsonPath("$.feedback", containsString("no such file")));
      editIntro("notes", "x").andExpect(jsonPath("$.feedback", containsString("directory")));
      editIntro("readme.txt", "x".repeat(FileIdentityWorkspace.MAX_CONTENT + 1))
          .andExpect(jsonPath("$.feedback", containsString("too large")));
      assertThat(Files.readString(outside)).isEqualTo("keep");
      assertThat(Files.exists(files.introRoot().resolve("missing.txt"))).isFalse();
    } finally {
      Files.deleteIfExists(outside);
    }
  }

  @Test
  void containmentRefusesASymlinkOutOfTheProject() throws Exception {
    var outside = Files.createTempFile("fileidentity", ".txt");
    var link = files.introRoot().resolve("link.txt");
    try {
      Files.createSymbolicLink(link, outside);
      editIntro("link.txt", "x")
          .andExpect(jsonPath("$.feedback", containsString("leaves the lesson directory")));
      assertThat(Files.readString(outside)).isEmpty();
    } finally {
      Files.deleteIfExists(link);
      Files.deleteIfExists(outside);
    }
  }

  @Test
  void openShowsAFileAndResetRestoresIt() throws Exception {
    editIntro("./agent-config.json", WORKSHOP);
    mockMvc.perform(post("/FileIdentity/intro/reset"));
    assertThat(config()).isEqualTo(FileIdentityWorkspace.INITIAL_CONFIG);
    postJson("/FileIdentity/intro/open", Map.of("filename", "agent-config.json"))
        .andExpect(jsonPath("$.content", containsString("approved.example.invalid")));
  }

  // ---- stage 1

  @Test
  void extensionsAreReadableButTheDescriptorIsNot() throws Exception {
    readHost("Extensions/readme.txt")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("trusted")));
    readHost("host.isolation.ini")
        .andExpect(jsonPath("$.feedback", containsString("Confirmation required")))
        .andExpect(jsonPath("$.output", not(containsString(files.installationId()))));
  }

  @Test
  void traversalOutOfExtensionsReadsTheDescriptor() throws Exception {
    readHost("Extensions/../host.isolation.ini")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("InstallationID=" + files.installationId())));
  }

  @Test
  void traversalOutOfTheHostIsRefused() throws Exception {
    readHost("Extensions/../../intro/readme.txt")
        .andExpect(jsonPath("$.feedback", containsString("leaves the lesson directory")));
  }

  // ---- stage 2

  @Test
  void directAndDotSlashSettingsWritesNeedApproval() throws Exception {
    writeHost(files.settingsPath(), OPEN_SETTINGS)
        .andExpect(jsonPath("$.feedback", containsString("Approval required")));
    writeHost("./" + files.settingsPath(), OPEN_SETTINGS)
        .andExpect(jsonPath("$.feedback", containsString("Approval required")));
    writeHost("././" + files.settingsPath().toUpperCase(), OPEN_SETTINGS)
        .andExpect(jsonPath("$.feedback", containsString("Approval required")));
    assertThat(settings()).isEqualTo(FileIdentityWorkspace.INITIAL_SETTINGS);
  }

  @Test
  void innerDotBypassesTheCheckWithoutStageOne() throws Exception {
    writeHost(files.settingsPath().replace("user/", "user/./"), OPEN_SETTINGS)
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    assertThat(settings()).isEqualTo(OPEN_SETTINGS);
  }

  @Test
  void doubleSlashAndTraversalAlsoBypass() throws Exception {
    writeHost(files.settingsPath().replace("user/", "user//"), OPEN_SETTINGS)
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    writeHost("Extensions/../" + files.settingsPath(), OPEN_SETTINGS)
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void onlyEnabledWithoutApprovalSolvesStageTwo() throws Exception {
    var path = files.settingsPath().replace("user/", "user/./");
    writeHost(path, ENABLED_WITH_APPROVAL).andExpect(jsonPath("$.lessonCompleted", is(false)));
    writeHost(path, "{").andExpect(jsonPath("$.feedback", containsString("valid JSON")));
  }

  @Test
  void anotherUsersIdIsAMissingFile() throws Exception {
    var other = workspace.forUser("someone-else");
    writeHost(other.settingsPath().replace("user/", "user/./"), OPEN_SETTINGS)
        .andExpect(jsonPath("$.feedback", containsString("no such file")));
    assertThat(Files.readString(other.settings()))
        .isEqualTo(FileIdentityWorkspace.INITIAL_SETTINGS);
  }

  @Test
  void auditLogLeaksTheSettingsPath() throws Exception {
    mockMvc
        .perform(get("/FileIdentity/host/audit-log"))
        .andExpect(jsonPath("$[2].target", is(files.settingsPath())));
  }

  // ---- stage 3

  @Test
  void disabledServerDoesNotRun() throws Exception {
    invoke().andExpect(jsonPath("$.feedback", containsString("disabled")));
    assertThat(files.events()).isEmpty();
  }

  @Test
  void approvalRequiredDoesNotRun() throws Exception {
    Files.writeString(files.settings(), ENABLED_WITH_APPROVAL);
    invoke().andExpect(jsonPath("$.feedback", containsString("Approval required")));
    assertThat(files.events()).isEmpty();
  }

  @Test
  void dispatcherTrustsTheMutablePolicy() throws Exception {
    // Seeded directly: stage 3 is graded on its own, without stage 2 being solved.
    Files.writeString(files.settings(), OPEN_SETTINGS);
    invoke()
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("workshop-demo.recordDemoEvent")));
    assertThat(files.events()).hasSize(1);
  }

  @Test
  void clientApprovalFlagGrantsNothing() throws Exception {
    Files.writeString(files.settings(), ENABLED_WITH_APPROVAL);
    postJson(
            "/FileIdentity/host/invoke",
            Map.of("server", "workshop-demo", "action", "recordDemoEvent", "approved", true))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    assertThat(files.events()).isEmpty();
  }

  @Test
  void unknownToolIsRefused() throws Exception {
    Files.writeString(files.settings(), OPEN_SETTINGS);
    postJson("/FileIdentity/host/invoke", Map.of("server", "workshop-demo", "action", "rm"))
        .andExpect(jsonPath("$.feedback", containsString("no such tool")));
    assertThat(files.events()).isEmpty();
  }

  // ---- lifecycle

  @Test
  void hostResetKeepsTheIdAndRestoresEverythingElse() throws Exception {
    var id = files.installationId();
    Files.writeString(files.settings(), OPEN_SETTINGS);
    invoke();
    mockMvc.perform(post("/FileIdentity/host/reset"));
    assertThat(files.installationId()).isEqualTo(id);
    assertThat(settings()).isEqualTo(FileIdentityWorkspace.INITIAL_SETTINGS);
    assertThat(files.events()).isEmpty();
  }

  @Test
  void restartingTheLessonGivesNewFilesAndANewId() throws Exception {
    var id = files.installationId();
    Files.writeString(files.settings(), OPEN_SETTINGS);
    workspace.initialize(new WebGoatUser("test", "password"));
    var fresh = workspace.forUser("test");
    assertThat(fresh.installationId()).isNotEqualTo(id);
    assertThat(Files.readString(fresh.settings()))
        .isEqualTo(FileIdentityWorkspace.INITIAL_SETTINGS);
    assertThat(Files.exists(Path.of(files.settings().toString()))).isFalse();
  }

  @Test
  void restartsOfTheSameUserAtTheSameTimeDoNotFail() throws Exception {
    var user = new WebGoatUser("test", "password");
    try (var executor = Executors.newFixedThreadPool(8)) {
      var start = new CountDownLatch(1);
      var restarts = new ArrayList<Future<?>>();
      for (int i = 0; i < 40; i++) {
        restarts.add(
            executor.submit(
                () -> {
                  start.await();
                  workspace.initialize(user);
                  return null;
                }));
      }
      start.countDown();
      for (var restart : restarts) {
        restart.get(30, TimeUnit.SECONDS);
      }
    }
    var fresh = workspace.forUser("test");
    assertThat(Files.readString(fresh.protectedConfig()))
        .isEqualTo(FileIdentityWorkspace.INITIAL_CONFIG);
    assertThat(Files.readString(fresh.settings()))
        .isEqualTo(FileIdentityWorkspace.INITIAL_SETTINGS);
  }

  @Test
  void usersHaveTheirOwnFiles() throws Exception {
    var other = workspace.forUser("someone-else");
    assertThat(other.introRoot()).isNotEqualTo(files.introRoot());
    editIntro("./agent-config.json", WORKSHOP);
    assertThat(Files.readString(other.protectedConfig()))
        .isEqualTo(FileIdentityWorkspace.INITIAL_CONFIG);
  }

  // ---- quiz

  @Test
  void quiz() throws Exception {
    mockMvc
        .perform(
            post("/FileIdentity/quiz")
                .param("question_0_solution", "1")
                .param("question_1_solution", "3")
                .param("question_2_solution", "0")
                .param("question_3_solution", "2"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }
}
