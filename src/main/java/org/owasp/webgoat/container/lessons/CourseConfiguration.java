/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.*;
import org.apache.commons.lang3.ArrayUtils;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.TrackedMapping;
import org.owasp.webgoat.container.session.Course;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Configuration
public class CourseConfiguration {
  private final List<Lesson> lessons;
  private final List<AssignmentEndpoint> assignments;
  private final String contextPath;

  public CourseConfiguration(
      List<Lesson> lessons,
      List<AssignmentEndpoint> assignments,
      @Value("${server.servlet.context-path}") String contextPath) {
    this.lessons = lessons;
    this.assignments = assignments;
    this.contextPath = contextPath.equals("/") ? "" : contextPath;
  }

  private void attachToLessonInParentPackage(
      AssignmentEndpoint assignmentEndpoint, String packageName) {
    if (packageName.equals("org.owasp.webgoat.lessons")) {
      throw new IllegalStateException(
          "No lesson found for assignment: '%s'"
              .formatted(assignmentEndpoint.getClass().getSimpleName()));
    }
    lessons.stream()
        .filter(l -> l.getClass().getPackageName().equals(packageName))
        .findFirst()
        .ifPresentOrElse(
            l -> l.addAssignment(toAssignment(assignmentEndpoint)),
            () ->
                attachToLessonInParentPackage(
                    assignmentEndpoint, packageName.substring(0, packageName.lastIndexOf("."))));
  }

  /**
   * For each assignment endpoint, find the lesson in the same package or if not found, find the
   * lesson in the parent package
   */
  private void attachToLesson(AssignmentEndpoint assignmentEndpoint) {
    lessons.stream()
        .filter(
            l ->
                l.getClass()
                    .getPackageName()
                    .equals(assignmentEndpoint.getClass().getPackageName()))
        .findFirst()
        .ifPresentOrElse(
            l -> l.addAssignment(toAssignment(assignmentEndpoint)),
            () -> {
              var assignmentPackageName = assignmentEndpoint.getClass().getPackageName();
              attachToLessonInParentPackage(
                  assignmentEndpoint,
                  assignmentPackageName.substring(0, assignmentPackageName.lastIndexOf(".")));
            });
  }

  private Assignment toAssignment(AssignmentEndpoint endpoint) {
    return new Assignment(
        endpoint.getClass().getSimpleName(),
        getPath(endpoint.getClass()),
        getHints(endpoint.getClass()));
  }

  @Bean
  @DependsOn("flyWayContainer") // the assignments are stored in its schema
  public Course course(AssignmentRepository assignmentRepository) {
    assignments.forEach(this::attachToLesson);

    // Check if all assignments are attached to a lesson
    var assignmentsAttachedToLessons =
        lessons.stream().mapToInt(l -> l.getAssignments().size()).sum();
    Assert.isTrue(
        assignmentsAttachedToLessons == assignments.size(),
        "Not all assignments are attached to a lesson, please check the configuration. The"
            + " following assignments are not attached to any lesson: "
            + findDiff());
    lessons.stream().flatMap(l -> l.getAssignments().stream()).forEach(assignmentRepository::store);
    return new Course(lessons);
  }

  private List<String> findDiff() {
    var matchedToLessons =
        lessons.stream().flatMap(l -> l.getAssignments().stream()).map(Assignment::getName).toList();
    var allAssignments = assignments.stream().map(a -> a.getClass().getSimpleName()).toList();

    var diff = new ArrayList<>(allAssignments);
    diff.removeAll(matchedToLessons);
    return diff;
  }

  private String getPath(Class<? extends AssignmentEndpoint> e) {
    return pathOf(e, contextPath);
  }

  /**
   * The path of an assignment: the mapping of its method that returns an {@link AttackResult}. With
   * several such mappings, the one marked {@link TrackedMapping}; Java does not define the order of
   * {@link Class#getMethods()}, so taking the first one gave a different path per platform.
   */
  static String pathOf(Class<? extends AssignmentEndpoint> e, String contextPath) {
    var mappings = new LinkedHashMap<Method, String>();
    for (Method m : e.getMethods()) {
      if (methodReturnTypeIsOfTypeAttackResult(m)) {
        var mapping = getMapping(m);
        if (mapping != null) {
          mappings.put(m, mapping);
        }
      }
    }
    if (mappings.isEmpty()) {
      throw new IllegalStateException(
          "Assignment endpoint: "
              + e
              + " has no mapping like @GetMapping/@PostMapping etc,with return type 'AttackResult' or"
              + " 'ResponseEntity<AttackResult>' please consider adding one");
    }
    if (mappings.size() == 1) {
      return contextPath + mappings.values().iterator().next();
    }
    var tracked =
        mappings.entrySet().stream()
            .filter(m -> m.getKey().isAnnotationPresent(TrackedMapping.class))
            .toList();
    if (tracked.size() != 1) {
      throw new IllegalStateException(
          "Assignment endpoint: %s has %d mappings that return an AttackResult (%s). Mark exactly one of them with @TrackedMapping, so its path does not depend on the order of the methods."
              .formatted(
                  e.getSimpleName(),
                  mappings.size(),
                  String.join(", ", new TreeSet<>(mappings.values()))));
    }
    return contextPath + tracked.getFirst().getValue();
  }

  private static boolean methodReturnTypeIsOfTypeAttackResult(Method m) {
    if (m.getReturnType() == AttackResult.class) {
      return true;
    }
    var genericType = m.getGenericReturnType();
    if (genericType instanceof ParameterizedType) {
      return ((ParameterizedType) m.getGenericReturnType()).getActualTypeArguments()[0]
          == AttackResult.class;
    }
    return false;
  }

  private static String getMapping(Method m) {
    String[] paths = null;
    // Find the path, either it is @GetMapping("/attack") of GetMapping(path = "/attack") both are
    // valid, we need to consider both
    if (m.getAnnotation(RequestMapping.class) != null) {
      paths =
          ArrayUtils.addAll(
              m.getAnnotation(RequestMapping.class).value(),
              m.getAnnotation(RequestMapping.class).path());
    } else if (m.getAnnotation(PostMapping.class) != null) {
      paths =
          ArrayUtils.addAll(
              m.getAnnotation(PostMapping.class).value(),
              m.getAnnotation(PostMapping.class).path());
    } else if (m.getAnnotation(GetMapping.class) != null) {
      paths =
          ArrayUtils.addAll(
              m.getAnnotation(GetMapping.class).value(), m.getAnnotation(GetMapping.class).path());
    } else if (m.getAnnotation(PutMapping.class) != null) {
      paths =
          ArrayUtils.addAll(
              m.getAnnotation(PutMapping.class).value(), m.getAnnotation(PutMapping.class).path());
    }
    if (paths == null) {
      return null;
    } else {
      return Arrays.stream(paths).filter(path -> !"".equals(path)).findFirst().orElse("");
    }
  }

  private List<String> getHints(Class<? extends AssignmentEndpoint> e) {
    if (e.isAnnotationPresent(AssignmentHints.class)) {
      return List.of(e.getAnnotationsByType(AssignmentHints.class)[0].value());
    }
    return Collections.emptyList();
  }
}
