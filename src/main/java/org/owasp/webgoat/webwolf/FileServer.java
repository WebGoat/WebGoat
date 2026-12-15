/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf;

import static java.util.Comparator.comparing;
import static org.springframework.http.MediaType.ALL_VALUE;

import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.TimeZone;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

/** Controller for uploading a file */
@Controller
@Slf4j
public class FileServer {

  private static final DateTimeFormatter dateTimeFormatter =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  /** Messages shown on the files page, the upload redirects to it with one of them. */
  static final String UPLOAD_SUCCESSFUL = "File uploaded successful";

  static final String NOTHING_TO_UPLOAD = "Nothing to upload";
  static final String UPLOAD_TOO_LARGE = "File is too large to upload";
  static final String INVALID_FILE_NAME = "Invalid file name";

  @Value("${webwolf.fileserver.location}")
  private String fileLocation;

  @Value("${server.address}")
  private String server;

  @Value("${server.servlet.context-path}")
  private String contextPath;

  @Value("${server.port}")
  private int port;

  @RequestMapping(
      path = "/file-server-location",
      consumes = ALL_VALUE,
      produces = MediaType.TEXT_PLAIN_VALUE)
  @ResponseBody
  public String getFileLocation() {
    return fileLocation;
  }

  @PostMapping(value = "/fileupload")
  public ModelAndView importFile(
      @RequestParam("file") MultipartFile multipartFile, Authentication authentication)
      throws IOException {
    var username = authentication.getName();
    if (multipartFile == null
        || multipartFile.isEmpty()
        || !StringUtils.hasText(multipartFile.getOriginalFilename())) {
      log.debug("No file selected for upload by {}", username);
      return redirectToFiles(NOTHING_TO_UPLOAD);
    }

    var destinationDir = Path.of(fileLocation, username).toAbsolutePath().normalize();
    var destinationFile = destinationFile(destinationDir, multipartFile.getOriginalFilename());
    if (destinationFile == null) {
      log.debug("Rejected upload by {} with an invalid file name", username);
      return redirectToFiles(INVALID_FILE_NAME);
    }

    Files.createDirectories(destinationDir);
    // DO NOT use multipartFile.transferTo(), see
    // https://stackoverflow.com/questions/60336929/java-nio-file-nosuchfileexception-when-file-transferto-is-called
    try (InputStream is = multipartFile.getInputStream()) {
      Files.deleteIfExists(destinationFile);
      Files.copy(is, destinationFile);
    }
    log.debug("File saved to {}", destinationFile);

    return redirectToFiles(UPLOAD_SUCCESSFUL);
  }

  /**
   * The file in the directory of the user to store an upload in. Only the last part of the
   * submitted name counts, a browser sends no directories but a hand-made request can.
   *
   * @return {@code null} when the name does not give a file inside {@code destinationDir}
   */
  static Path destinationFile(Path destinationDir, String originalFilename) {
    var name = originalFilename.substring(
        Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\')) + 1);
    if (!StringUtils.hasText(name) || ".".equals(name.strip()) || "..".equals(name.strip())) {
      return null;
    }
    try {
      var destinationFile = destinationDir.resolve(name).normalize();
      if (!destinationDir.equals(destinationFile.getParent())) {
        return null;
      }
      return destinationFile;
    } catch (InvalidPathException e) {
      return null;
    }
  }

  private static ModelAndView redirectToFiles(String message) {
    return new ModelAndView(
        new RedirectView("files", true), new ModelMap().addAttribute("uploadSuccess", message));
  }

  @GetMapping(value = "/files")
  public ModelAndView getFiles(
      HttpServletRequest request, Authentication authentication, TimeZone timezone) {
    String username = (null != authentication) ? authentication.getName() : "anonymous";
    File destinationDir = new File(fileLocation, username);

    ModelAndView modelAndView = new ModelAndView();
    modelAndView.setViewName("files");
    // the message of the upload we are redirected from, see importFile and
    // FileUploadExceptionAdvice
    var uploadMessage = request.getParameter("uploadSuccess");
    if (StringUtils.hasText(uploadMessage)) {
      modelAndView.addObject("uploadSuccess", uploadMessage);
      modelAndView.addObject("uploadFailed", !UPLOAD_SUCCESSFUL.equals(uploadMessage));
    }

    record UploadedFile(String name, String size, String link, String creationTime) {}

    var uploadedFiles = new ArrayList<UploadedFile>();
    File[] files = destinationDir.listFiles(File::isFile);
    if (files != null) {
      for (File file : files) {
        String size = FileUtils.byteCountToDisplaySize(file.length());
        String link = String.format("files/%s/%s", username, file.getName());
        uploadedFiles.add(
            new UploadedFile(file.getName(), size, link, getCreationTime(timezone, file)));
      }
    }

    modelAndView.addObject(
        "files",
        uploadedFiles.stream().sorted(comparing(UploadedFile::creationTime).reversed()).toList());
    modelAndView.addObject("webwolf_url", "http://" + server + ":" + port + contextPath);
    return modelAndView;
  }

  private String getCreationTime(TimeZone timezone, File file) {
    try {
      FileTime creationTime = (FileTime) Files.getAttribute(file.toPath(), "creationTime");
      ZonedDateTime zonedDateTime = creationTime.toInstant().atZone(timezone.toZoneId());
      return dateTimeFormatter.format(zonedDateTime);
    } catch (IOException e) {
      return "unknown";
    }
  }
}
