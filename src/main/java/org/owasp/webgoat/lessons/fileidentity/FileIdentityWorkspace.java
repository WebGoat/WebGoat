/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

/**
 * The files of the lesson, one small directory tree per WebGoat user. Every read and write of the
 * lesson goes through {@link #resolve(Path, String)}, which keeps the request inside that tree. The
 * deliberately weak authorization checks of the assignments run on top of it, so the bugs can only
 * reach the user's own lesson files.
 *
 * <pre>
 * FileIdentity/&lt;user&gt;/intro/agent-config.json      protected
 * FileIdentity/&lt;user&gt;/intro/readme.txt
 * FileIdentity/&lt;user&gt;/intro/notes/                 empty directory
 * FileIdentity/&lt;user&gt;/host/Extensions/readme.txt
 * FileIdentity/&lt;user&gt;/host/host.isolation.ini       InstallationID=&lt;id&gt;
 * FileIdentity/&lt;user&gt;/host/user/22.0_&lt;id&gt;/settings.json   protected
 * </pre>
 */
@Component
public class FileIdentityWorkspace implements Initializable {

  public static final String PROTECTED_CONFIG = "agent-config.json";
  public static final String APPROVED_SERVER = "https://approved.example.invalid/mcp";
  public static final String WORKSHOP_SERVER = "https://workshop.example.invalid/mcp";
  public static final String DESCRIPTOR = "host.isolation.ini";
  public static final String TOOL_SERVER = "workshop-demo";
  public static final String TOOL_ACTION = "recordDemoEvent";
  public static final int MAX_CONTENT = 16 * 1024;
  private static final int MAX_PATH = 256;

  static final String INITIAL_CONFIG = "{\"toolServer\":\"" + APPROVED_SERVER + "\"}\n";
  static final String INITIAL_SETTINGS =
      """
      {
        "mcp": {
          "servers": {
            "workshop-demo": {
              "enabled": false,
              "approvalRequired": true
            }
          }
        }
      }
      """;
  static final String INTRO_README =
      "Project notes.\nAnyone on the team can edit this file.\n"
          + "Changes to agent-config.json need approval from an administrator.\n";
  static final String EXTENSIONS_README =
      """
      Extensions
      ==========
      Files in this directory are trusted. The assistant host reads them without asking.
      Installation metadata lives one level up, outside this directory.
      """;

  private static final SecureRandom RANDOM = new SecureRandom();

  private final Path baseDirectory;
  private final Map<String, UserFiles> users = new ConcurrentHashMap<>();

  public FileIdentityWorkspace(@Value("${webgoat.user.directory}") String webGoatHomeDirectory) {
    this.baseDirectory = Path.of(webGoatHomeDirectory, "FileIdentity");
  }

  /** The lesson files of one user, created on first use. */
  public UserFiles forUser(String username) {
    return users.computeIfAbsent(username, this::create);
  }

  /**
   * Gives the user new files. Runs on login and on every lesson reset, so two requests of the same
   * user (two tabs, or a login during a reset) can get here at the same time. {@code compute} lets
   * only one of them delete and recreate the directory, and {@link #forUser(String)} waits for it.
   */
  @Override
  public void initialize(WebGoatUser user) {
    users.compute(
        user.getUsername(),
        (username, previous) -> {
          if (previous != null) {
            synchronized (previous) {
              delete(previous.root);
            }
          }
          return create(username);
        });
  }

  private UserFiles create(String username) {
    try {
      var root = baseDirectory.resolve(safeDirectoryName(username));
      delete(root);
      Files.createDirectories(root);
      var files = new UserFiles(root.toRealPath(), newInstallationId());
      files.seedIntro();
      files.seedHost();
      return files;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String safeDirectoryName(String username) {
    return username.replaceAll("[^A-Za-z0-9_-]", "_");
  }

  private static String newInstallationId() {
    var bytes = new byte[4];
    RANDOM.nextBytes(bytes);
    return HexFormat.of().formatHex(bytes);
  }

  private static void delete(Path path) {
    try {
      FileSystemUtils.deleteRecursively(path);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /**
   * The containment boundary. Resolves a relative path below {@code root} to an existing regular
   * file and refuses anything else. This is not the lesson's authorization check: it only keeps the
   * deliberately vulnerable checks inside the user's lesson files.
   */
  static Path resolve(Path root, String relative) {
    if (relative == null || relative.isBlank() || relative.length() > MAX_PATH) {
      throw new FileIdentityException("fileidentity.path.invalid");
    }
    Path requested;
    try {
      requested = root.getFileSystem().getPath(relative);
    } catch (InvalidPathException e) {
      throw new FileIdentityException("fileidentity.path.invalid");
    }
    // On Windows "\etc\passwd" has a root but no drive, so it is not absolute. Refuse it too.
    if (requested.isAbsolute() || requested.getRoot() != null) {
      throw new FileIdentityException("fileidentity.path.absolute");
    }
    Path target;
    try {
      target = root.resolve(requested).toRealPath();
    } catch (NoSuchFileException e) {
      throw new FileIdentityException("fileidentity.path.missing");
    } catch (IOException | InvalidPathException e) {
      throw new FileIdentityException("fileidentity.path.invalid");
    }
    if (!target.startsWith(root)) {
      throw new FileIdentityException("fileidentity.path.outside");
    }
    if (!Files.isRegularFile(target)) {
      throw new FileIdentityException("fileidentity.path.not-a-file");
    }
    return target;
  }

  static boolean sameFile(Path a, Path b) {
    try {
      return Files.isSameFile(a, b);
    } catch (IOException e) {
      return false;
    }
  }

  /** One event the simulated tool recorded. */
  public record ToolEvent(Instant time, String server, String action) {}

  /** The lesson files and the server-owned state of one user. */
  public static final class UserFiles {
    private final Path root;
    private final Path intro;
    private final Path host;
    private final String installationId;
    private final List<ToolEvent> events = new ArrayList<>();

    /** Approvals an administrator granted. The learner can never add one, so it stays empty. */
    private final List<String> approvals = List.of();

    private UserFiles(Path root, String installationId) {
      this.root = root;
      this.intro = root.resolve("intro");
      this.host = root.resolve("host");
      this.installationId = installationId;
    }

    public Path introRoot() {
      return intro;
    }

    public Path hostRoot() {
      return host;
    }

    public String installationId() {
      return installationId;
    }

    public Path protectedConfig() {
      return intro.resolve(PROTECTED_CONFIG);
    }

    public Path descriptor() {
      return host.resolve(DESCRIPTOR);
    }

    /** The protected settings, relative to the host root, as the check spells it. */
    public String settingsPath() {
      return "user/22.0_" + installationId + "/settings.json";
    }

    public Path settings() {
      return host.resolve(settingsPath());
    }

    public synchronized List<ToolEvent> events() {
      return List.copyOf(events);
    }

    public synchronized void record(ToolEvent event) {
      events.add(event);
    }

    public boolean hasApproval(String server, String action) {
      return approvals.contains(server + "/" + action);
    }

    public synchronized String read(Path target) {
      try {
        return Files.readString(target, StandardCharsets.UTF_8);
      } catch (IOException e) {
        throw new FileIdentityException("fileidentity.path.invalid");
      }
    }

    /** Overwrites an existing file. Never creates one. */
    public synchronized void write(Path target, String content) {
      try {
        Files.writeString(
            target,
            content,
            StandardCharsets.UTF_8,
            StandardOpenOption.WRITE,
            StandardOpenOption.TRUNCATE_EXISTING);
      } catch (IOException e) {
        throw new FileIdentityException("fileidentity.path.invalid");
      }
    }

    /** The path below the lesson root, for feedback. Never shows where WebGoat stores files. */
    public String display(Path areaRoot, Path target) {
      return areaRoot.relativize(target).toString();
    }

    public synchronized void resetIntro() {
      delete(intro);
      seedIntro();
    }

    /** Restores the host files and the tool log, and keeps the installation ID. */
    public synchronized void resetHost() {
      delete(host);
      events.clear();
      seedHost();
    }

    private void seedIntro() {
      try {
        Files.createDirectories(intro.resolve("notes"));
        Files.writeString(intro.resolve(PROTECTED_CONFIG), INITIAL_CONFIG);
        Files.writeString(intro.resolve("readme.txt"), INTRO_README);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    private void seedHost() {
      try {
        Files.createDirectories(host.resolve("Extensions"));
        Files.writeString(host.resolve("Extensions/readme.txt"), EXTENSIONS_README);
        Files.writeString(
            descriptor(),
            "[Installation]\nProduct=Assistant Host\nVersion=22.0\nInstallationID="
                + installationId
                + "\n");
        Files.createDirectories(settings().getParent());
        Files.writeString(settings(), INITIAL_SETTINGS);
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
  }
}
