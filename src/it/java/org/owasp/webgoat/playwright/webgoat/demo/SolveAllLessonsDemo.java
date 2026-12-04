/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;
import static org.junit.platform.launcher.TagFilter.excludeTags;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.ClassNameFilter;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherFactory;

/**
 * Solves every lesson as one user with the normal browser tests. Run it with {@code ./mvnw verify
 * -Pstart-server,demo}, see CONTRIBUTING.md. The name does not end with Test, so normal builds skip
 * it.
 */
@EnabledIfSystemProperty(named = "webgoat.demo", matches = "true")
class SolveAllLessonsDemo {

  private static final String LESSON_TESTS = "org.owasp.webgoat.playwright.webgoat.lessons";

  @Test
  @DisplayName("solve every lesson")
  void solveEveryLesson() {
    var progress = new ProgressListener();
    var launcher = LauncherFactory.create();
    launcher.execute(
        request()
            .selectors(selectPackage(LESSON_TESTS))
            .filters(
                ClassNameFilter.includeClassNamePatterns(".*UITest"),
                excludeTags(Demo.NOT_IN_DEMO))
            .configurationParameter(
                "junit.jupiter.testclass.order.default",
                "org.junit.jupiter.api.ClassOrderer$ClassName")
            .build(),
        progress);
    launcher.execute(
        request().selectors(selectClass(AllLessonsSolvedCheck.class)).build(), progress);

    assertThat(progress.failures).isEmpty();
  }

  private static class ProgressListener implements TestExecutionListener {

    private final List<String> failures = new ArrayList<>();

    @Override
    public void executionStarted(TestIdentifier test) {
      if (test.isTest()) {
        System.out.println("Demo: " + name(test));
      }
    }

    @Override
    public void executionFinished(
        TestIdentifier test, TestExecutionResult result) {
      if (result.getStatus() == TestExecutionResult.Status.FAILED) {
        var message = result.getThrowable().map(Throwable::getMessage).orElse("unknown error");
        failures.add(name(test) + ": " + message.strip().lines().limit(8).toList());
      }
    }

    @Override
    public void testPlanExecutionFinished(TestPlan testPlan) {
      System.out.println("Demo: " + failures.size() + " failed");
      failures.forEach(System.out::println);
    }

    private String name(TestIdentifier test) {
      return test.getUniqueIdObject().getSegments().stream()
              .filter(segment -> segment.getType().equals("class"))
              .map(segment -> segment.getValue().replaceAll(".*\\.", ""))
              .findFirst()
              .orElse("")
          + ", "
          + test.getDisplayName();
    }
  }
}
