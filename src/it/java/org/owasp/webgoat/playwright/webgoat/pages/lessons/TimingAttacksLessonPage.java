/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webGoatUrl;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public class TimingAttacksLessonPage extends LessonPage {

  private String session;

  public TimingAttacksLessonPage(Page page) {
    super(page);
  }

  public Locator title() {
    return getPage().locator("#lesson-title");
  }

  public String recoverFirstByte() {
    return IntStream.range(0, 256)
        .mapToObj(candidate -> new Candidate(candidate, minimumDuration(candidate, 3)))
        .max(Comparator.comparingLong(Candidate::durationNanos))
        .map(candidate -> "%02x".formatted(candidate.value()))
        .orElseThrow();
  }

  /** Recover a tag when only the matching bytes slow down the response. */
  public String recoverTag() {
    // The fastest response of every candidate has the least delay from other causes.
    return recoverTag(
        "verify-tag", "WebGoat", 0, List.of(new Round(3, 24), new Round(5, 6), new Round(8, 1)));
  }

  /** Recover a tag from an endpoint with more random delay than a matching byte adds. */
  public String recoverNoisyTag() {
    // An average needs many responses. Every round measures fewer candidates more often.
    return recoverTag(
        "verify-noisy",
        "WebGoat with noise",
        0.9,
        List.of(new Round(8, 128), new Round(12, 32), new Round(30, 6), new Round(60, 1)));
  }

  private String recoverTag(String path, String message, double fraction, List<Round> rounds) {
    try (var client = HttpClient.newHttpClient()) {
      for (int attempt = 0; attempt < 3; attempt++) {
        var tag = new StringBuilder();
        while (tag.length() < 6) {
          tag.append(slowestByte(client, path, message, tag.toString(), fraction, rounds));
        }
        // The response tells whether the complete tag is valid, so the last byte needs no timing.
        for (int last = 0; last < 256; last++) {
          var candidate = tag + "%02x".formatted(last);
          if (send(client, path, message, candidate).body().equals("Valid signature")) {
            return candidate;
          }
        }
      }
    }
    throw new AssertionError("No tag found, the response times differ too much");
  }

  private String slowestByte(
      HttpClient client,
      String path,
      String message,
      String prefix,
      double fraction,
      List<Round> rounds) {
    var durations = new HashMap<String, List<Long>>();
    for (int value = 0; value < 256; value++) {
      durations.put("%02x".formatted(value), new ArrayList<>());
    }
    for (var round : rounds) {
      for (int sample = 0; sample < round.samples(); sample++) {
        durations.forEach(
            (value, measured) -> {
              var signature = prefix + value + "00".repeat(3 - prefix.length() / 2);
              long start = System.nanoTime();
              send(client, path, message, signature);
              measured.add(System.nanoTime() - start);
            });
      }
      var slowest =
          durations.entrySet().stream()
              .sorted(
                  Comparator.comparingDouble(
                      entry -> -averageOfFastest(entry.getValue(), fraction)))
              .limit(round.keep())
              .map(Map.Entry::getKey)
              .toList();
      durations.keySet().retainAll(slowest);
    }
    return durations.keySet().iterator().next();
  }

  /** The average of the fastest part of the durations, at least of the fastest one. */
  private double averageOfFastest(List<Long> durations, double fraction) {
    return durations.stream()
        .sorted()
        .limit(Math.max(1, (long) (durations.size() * fraction)))
        .mapToLong(Long::longValue)
        .average()
        .orElseThrow();
  }

  /** Uses the session of the browser, like the curl commands in the lesson. */
  private HttpResponse<String> send(
      HttpClient client, String path, String message, String signature) {
    var url =
        webGoatUrl(
            "crypto/timing/%s?message=%s&signature=%s"
                .formatted(path, message.replace(" ", "%20"), signature));
    var request =
        HttpRequest.newBuilder(URI.create(url)).header("Cookie", sessionCookie()).build();
    try {
      var response = client.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != 200) {
        throw new IllegalStateException("Timing oracle returned HTTP " + response.statusCode());
      }
      return response;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  private String sessionCookie() {
    if (session == null) {
      session =
          getPage().context().cookies().stream()
              .filter(cookie -> cookie.name.equals("JSESSIONID"))
              .map(cookie -> "JSESSIONID=" + cookie.value)
              .findFirst()
              .orElseThrow();
    }
    return session;
  }

  public void submitTag(String action, String tag) {
    var form = getPage().locator("form[action$='/crypto/timing/%s']".formatted(action));
    form.locator("input[name='signature']").fill(tag);
    form.locator("button[type='submit']").click();
  }

  public Locator tagFeedback(String action) {
    return getPage()
        .locator("form[action$='/crypto/timing/%s'] ~ .attack-feedback".formatted(action));
  }

  /** How often to measure every candidate that is left, and how many to keep after that. */
  private record Round(int samples, int keep) {}

  public void submitFirstByte(String firstByte) {
    var form = getPage().locator("form[action$='/crypto/timing/first-byte']");
    form.locator("input[name='firstByte']").fill(firstByte);
    form.locator("button[type='submit']").click();
  }

  public Locator firstByteFeedback() {
    return getPage()
        .locator("form[action$='/crypto/timing/first-byte'] ~ .attack-feedback");
  }

  public void submitMitigation(String cause, String mitigation) {
    var form = getPage().locator("form[action$='/crypto/timing/mitigation']");
    form.locator("input[name='cause'][value='" + cause + "']").check();
    form.locator("input[name='mitigation'][value='" + mitigation + "']").check();
    form.locator("button[type='submit']").click();
  }

  public Locator mitigationFeedback() {
    return getPage().locator("form[action$='/crypto/timing/mitigation'] ~ .attack-feedback");
  }

  private long minimumDuration(int candidate, int samples) {
    return IntStream.range(0, samples)
        .mapToLong(ignored -> measure(candidate))
        .min()
        .orElseThrow();
  }

  private long measure(int candidate) {
    String signature = "%02x000000".formatted(candidate);
    long start = System.nanoTime();
    APIResponse response =
        getPage()
            .request()
            .get(
                webGoatUrl(
                    "crypto/timing/verify?message=WebGoat&signature=" + signature));
    long duration = System.nanoTime() - start;
    try {
      if (!response.ok()) {
        throw new IllegalStateException("Timing oracle returned HTTP " + response.status());
      }
      return duration;
    } finally {
      response.dispose();
    }
  }

  private record Candidate(int value, long durationNanos) {}
}
