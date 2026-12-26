/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.owasp.webgoat.webwolf.files.UploadedFile;
import org.owasp.webgoat.webwolf.files.UploadedFileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

/** Controller for uploading and hosting files, they are in the database to survive a restart. */
@Controller
@RequiredArgsConstructor
@Slf4j
public class FileServer {

  private static final DateTimeFormatter dateTimeFormatter =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  /** Messages shown on the files page, the upload redirects to it with one of them. */
  static final String UPLOAD_SUCCESSFUL = "File uploaded successful";

  static final String NOTHING_TO_UPLOAD = "Nothing to upload";
  static final String UPLOAD_TOO_LARGE = "File is too large to upload";
  static final String INVALID_FILE_NAME = "Invalid file name";

  private static final int MAX_FILE_NAME_LENGTH = 255;

  @Value("${server.address}")
  private String server;

  @Value("${server.servlet.context-path}")
  private String contextPath;

  @Value("${server.port}")
  private int port;

  private final UploadedFileRepository uploadedFiles;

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

    var name = fileName(multipartFile.getOriginalFilename());
    if (name == null) {
      log.debug("Rejected upload by {} with an invalid file name", username);
      return redirectToFiles(INVALID_FILE_NAME);
    }

    var uploadedFile =
        uploadedFiles
            .findByUsernameAndName(username, name)
            .orElseGet(() -> new UploadedFile(username, name));
    uploadedFile.replaceContent(multipartFile.getBytes());
    uploadedFiles.save(uploadedFile);
    log.debug("File {} of {} saved", name, username);

    return redirectToFiles(UPLOAD_SUCCESSFUL);
  }

  /**
   * The name to store an upload under. Only the last part of the submitted name counts, a browser
   * sends no directories but a hand-made request can.
   *
   * @return {@code null} when there is no usable name
   */
  private static String fileName(String originalFilename) {
    var name =
        originalFilename.substring(
            Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\')) + 1);
    if (!StringUtils.hasText(name)
        || ".".equals(name.strip())
        || "..".equals(name.strip())
        || name.length() > MAX_FILE_NAME_LENGTH
        || name.chars().anyMatch(Character::isISOControl)) {
      return null;
    }
    return name;
  }

  private static ModelAndView redirectToFiles(String message) {
    return new ModelAndView(
        new RedirectView("files", true), new ModelMap().addAttribute("uploadSuccess", message));
  }

  @GetMapping(value = "/files")
  public ModelAndView getFiles(
      HttpServletRequest request, Authentication authentication, TimeZone timezone) {
    String username = (null != authentication) ? authentication.getName() : "anonymous";

    ModelAndView modelAndView = new ModelAndView();
    modelAndView.setViewName("files");
    // the message of the upload we are redirected from, see importFile and
    // FileUploadExceptionAdvice
    var uploadMessage = request.getParameter("uploadSuccess");
    if (StringUtils.hasText(uploadMessage)) {
      modelAndView.addObject("uploadSuccess", uploadMessage);
      modelAndView.addObject("uploadFailed", !UPLOAD_SUCCESSFUL.equals(uploadMessage));
    }

    record FileRow(String name, String size, String link, String creationTime) {}

    modelAndView.addObject(
        "files",
        uploadedFiles.findByUsernameOrderByCreatedDesc(username).stream()
            .map(
                file ->
                    new FileRow(
                        file.name(),
                        FileUtils.byteCountToDisplaySize(file.size()),
                        String.format("files/%s/%s", username, file.name()),
                        dateTimeFormatter.format(file.created().atZone(timezone.toZoneId()))))
            .toList());
    modelAndView.addObject("webwolf_url", "http://" + server + ":" + port + contextPath);
    return modelAndView;
  }

  @GetMapping("/files/{username}/{filename}")
  public ResponseEntity<Resource> getFile(
      @PathVariable String username, @PathVariable String filename) {
    return uploadedFiles
        .findByUsernameAndName(username, filename)
        .map(
            file ->
                ResponseEntity.ok()
                    .lastModified(file.getCreated())
                    // without it Spring names every file f.txt
                    .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                            .filename(filename, StandardCharsets.UTF_8)
                            .build()
                            .toString())
                    .contentType(
                        MediaTypeFactory.getMediaType(filename)
                            .orElse(MediaType.APPLICATION_OCTET_STREAM))
                    .<Resource>body(new ByteArrayResource(file.getContent())))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }
}
