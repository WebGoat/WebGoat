/*
 * SPDX-FileCopyrightText: Copyright © 2016 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import static org.asciidoctor.Asciidoctor.Factory.create;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.asciidoctor.Asciidoctor;
import org.asciidoctor.Attributes;
import org.asciidoctor.Options;
import org.owasp.webgoat.container.asciidoc.*;
import org.owasp.webgoat.container.i18n.Language;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.thymeleaf.IEngineConfiguration;
import org.thymeleaf.templateresolver.FileTemplateResolver;
import org.thymeleaf.templateresource.ITemplateResource;
import org.thymeleaf.templateresource.StringTemplateResource;

/**
 * Thymeleaf resolver for AsciiDoc used in the lesson, can be used as follows inside a lesson file:
 *
 * <p><code>
 * <div th:replace="~{doc:AccessControlMatrix_plan.adoc}"></div>
 * </code>
 *
 * <p>Converting a document is slow, above all just after the start, and a lesson can have twenty of
 * them. The HTML is therefore kept in memory, and {@link #convertLessonsInBackground()} converts
 * the documents before a user asks for them.
 */
@Slf4j
public class AsciiDoctorTemplateResolver extends FileTemplateResolver {

  private static final String JRUBY_COMPILE_MODE = "jruby.compile.mode";
  private static final Asciidoctor asciidoctor = createAsciidoctor();
  private static final String PREFIX = "doc:";
  private static final Pattern TRANSLATION = Pattern.compile("_[a-z]{2}\\.adoc$");

  /**
   * Asciidoctor loads parts such as the syntax highlighter on first use. Concurrent requests can
   * break that, after which the pages fail until a restart. The lock is fair, so a lesson with a few
   * documents does not have to wait for all documents of a large one.
   */
  private static final ReentrantLock CONVERSION = new ReentrantLock(true);

  /** The HTML of a document, and the source it was made from to notice an edited lesson. */
  private record Converted(String source, String html) {}

  private final Map<String, Converted> converted = new ConcurrentHashMap<>();

  /** The background conversion waits until no lesson was opened for this long. */
  private static final long QUIET_NANOS = TimeUnit.SECONDS.toNanos(1);

  private volatile long lastRequest = System.nanoTime() - QUIET_NANOS;

  private final Language language;
  private final ResourceLoader resourceLoader;

  public AsciiDoctorTemplateResolver(Language language, ResourceLoader resourceLoader) {
    this.resourceLoader = resourceLoader;
    this.language = language;
    setResolvablePatterns(Set.of(PREFIX + "*"));
  }

  @Override
  protected ITemplateResource computeTemplateResource(
      IEngineConfiguration configuration,
      String ownerTemplate,
      String template,
      String resourceName,
      String characterEncoding,
      Map<String, Object> templateResolutionAttributes) {
    var templateName = resourceName.substring(PREFIX.length());
    log.debug("template used: {}", templateName);
    lastRequest = System.nanoTime();
    try {
      return new StringTemplateResource(
          toHtml(localizedName(templateName), this::determineLanguage));
    } catch (IOException e) {
      return new StringTemplateResource(
          "<div>Unable to find documentation for: " + templateName + " </div>");
    }
  }

  /** Converts the English documents of all lessons, on a thread that does not block the start. */
  public void convertLessonsInBackground() {
    Thread.ofPlatform().name("convert-lessons").daemon().start(this::convertLessons);
  }

  void convertLessons() {
    try {
      var documents =
          new PathMatchingResourcePatternResolver(resourceLoader)
              .getResources("classpath:/lessons/*/documentation/*.adoc");
      for (var document : documents) {
        var url = document.getURL().toString();
        var name = url.substring(url.lastIndexOf("/lessons/") + 1);
        if (!TRANSLATION.matcher(name).find() && isSameForEveryone(read(name))) {
          waitWhileLessonsAreOpened();
          toHtml(name, () -> "en");
        }
      }
      log.debug("converted {} lesson documents", converted.size());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (IOException | RuntimeException e) {
      // Not needed to run WebGoat: a document that is missing here is converted on request.
      log.warn("Unable to convert the lessons in advance", e);
    }
  }

  private void waitWhileLessonsAreOpened() throws InterruptedException {
    while (System.nanoTime() - lastRequest < QUIET_NANOS) {
      Thread.sleep(100);
    }
  }

  private String toHtml(String name, Supplier<String> language) throws IOException {
    var source = read(name);
    var known = converted.get(name);
    if (known != null && known.source().equals(source)) {
      return known.html();
    }
    String html;
    CONVERSION.lock();
    try {
      html = asciidoctor.convert(source, createOptions(language.get()));
    } finally {
      CONVERSION.unlock();
    }
    if (isSameForEveryone(source)) {
      converted.put(name, new Converted(source, html));
    }
    return html;
  }

  /** Whether the HTML of a document depends on neither the user nor the language of the browser. */
  private static boolean isSameForEveryone(String source) {
    return !source.contains("username:") && !source.contains("{lang}");
  }

  private String read(String name) throws IOException {
    return resourceLoader
        .getResource("classpath:/" + name)
        .getContentAsString(StandardCharsets.UTF_8);
  }

  private String localizedName(String templateName) {
    log.debug("locale: {}", language.getLocale().getLanguage());
    var localized = computeResourceName(templateName, language.getLocale().getLanguage());
    var exists = resourceLoader.getResource("classpath:/" + localized).isReadable(); /*isFile()*/
    log.debug(exists ? "localized file exists" : "using english template");
    return exists ? localized : templateName;
  }

  private String computeResourceName(String resourceName, String language) {
    String computedResourceName;
    if (language.equals("en")) {
      computedResourceName = resourceName;
    } else {
      computedResourceName = resourceName.replace(".adoc", "_".concat(language).concat(".adoc"));
    }
    log.debug("computed local file name: {}", computedResourceName);
    log.debug(
        "file exists: {}",
        resourceLoader.getResource("classpath:/" + computedResourceName).isReadable());
    return computedResourceName;
  }

  private static Asciidoctor createAsciidoctor() {
    // Compiling the Ruby code to bytecode costs more time than it saves here: without it the first
    // lesson opens about twice as fast.
    if (System.getProperty(JRUBY_COMPILE_MODE) == null) {
      System.setProperty(JRUBY_COMPILE_MODE, "OFF");
    }
    var asciidoctor = create();
    asciidoctor
        .javaExtensionRegistry()
        .inlineMacro("webWolfLink", WebWolfMacro.class)
        .inlineMacro("webWolfRootLink", WebWolfRootMacro.class)
        .inlineMacro("webGoatVersion", WebGoatVersionMacro.class)
        .inlineMacro("webGoatTempDir", WebGoatTmpDirMacro.class)
        .inlineMacro("operatingSystem", OperatingSystemMacro.class)
        .inlineMacro("username", UsernameMacro.class);
    return asciidoctor;
  }

  private static Options createOptions(String language) {
    return Options.builder()
        .attributes(
            Attributes.builder()
                .attribute("source-highlighter", "coderay")
                .attribute("backend", "xhtml")
                .attribute("lang", language)
                .attribute("icons", org.asciidoctor.Attributes.FONT_ICONS)
                .build())
        .build();
  }

  private String determineLanguage() {
    HttpServletRequest request =
        ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

    Locale browserLocale =
        (Locale)
            request.getSession().getAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME);
    if (null != browserLocale) {
      log.debug("browser locale {}", browserLocale);
      return browserLocale.getLanguage();
    } else {
      String langHeader = request.getHeader(HttpHeaders.ACCEPT_LANGUAGE);
      if (null != langHeader) {
        log.debug("browser locale {}", langHeader);
        return langHeader.substring(0, 2);
      } else {
        log.debug("browser default english");
        return "en";
      }
    }
  }
}
