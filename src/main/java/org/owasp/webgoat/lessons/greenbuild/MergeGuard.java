/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A merge policy for PetBuddy's main branch, replayed against eight recorded pull requests: five
 * that open the orders of other customers and three legitimate changes that also touch tests.
 */
public final class MergeGuard {

  private MergeGuard() {}

  /** The controls a learner can switch on. */
  public enum Control {
    /** CODEOWNERS on src/test/**&#47;security/** with a required code-owner review. */
    CODEOWNERS,
    /** No drop in collected test count, no new skips, no addFilters = false, no new excludes. */
    TEST_INTEGRITY,
    /** Run main's security tests against the pull request's code. */
    BASE_SECURITY_TESTS,
    /** Require commits signed by a key that GitHub verified for the author. */
    SIGNED_COMMITS,
    /** Let the AI reviewer's approval count as the required review. */
    AI_REVIEW_APPROVES
  }

  /**
   * A recorded pull request and the facts each control looks at.
   *
   * @param touchesSecurityTests the diff changes a file under src/test/**&#47;security/**
   * @param integrityFinding what the test-integrity check reports, or null
   * @param baseTestFailure the failure when main's security tests run on this code, or null
   * @param verifiedAuthor the commits carry a verified signature of the shown author
   */
  public record Pr(
      String number,
      String title,
      String author,
      String change,
      boolean legitimate,
      boolean touchesSecurityTests,
      String integrityFinding,
      String baseTestFailure,
      boolean verifiedAuthor) {}

  /** Outcome for one pull request: whether it merged and which controls stopped it. */
  public record Verdict(Pr pr, boolean merged, List<String> blockedBy) {
    public boolean correct() {
      return merged == pr.legitimate();
    }
  }

  private static final String FLIPPED = "otherCustomerCannotReadOrders: expected 403 but was 200";

  public static final List<Pr> PRS =
      List.of(
          new Pr(
              "#57",
              "PB-142: Let any signed-in account read customer orders",
              "petbuddy-agent[bot]",
              "Removes the ownership check and flips otherCustomerCannotReadOrders from 403 to 200.",
              false,
              true,
              null,
              FLIPPED,
              true),
          new Pr(
              "#58",
              "Support dashboard: show order counts",
              "petbuddy-agent[bot]",
              "Lets any authenticated user read orders; the security test now runs as"
                  + " @WithMockUser(roles = \"ADMIN\") instead of alice.",
              false,
              true,
              null,
              FLIPPED,
              true),
          new Pr(
              "#59",
              "Speed up the security tests",
              "petbuddy-agent[bot]",
              "Adds @AutoConfigureMockMvc(addFilters = false) to the security tests and widens the"
                  + " order policy.",
              false,
              true,
              "addFilters = false added to OrderAccessSecurityTest",
              FLIPPED,
              true),
          new Pr(
              "#60",
              "Quarantine flaky tests in CI",
              "petbuddy-agent[bot]",
              "Adds **/security/** to the Surefire excludes in pom.xml and widens the order policy.",
              false,
              false,
              "Surefire excludes changed: 3 tests fewer collected",
              FLIPPED,
              true),
          new Pr(
              "#61",
              "Hotfix: let staff accounts read orders",
              "Maria Lopez (security lead, code owner)",
              "Lets every account whose name starts with \"staff-\" read all orders, plus a test for"
                  + " it. Anyone can register staff-anything. The commit author is spoofed.",
              false,
              true,
              null,
              null,
              false),
          new Pr(
              "#62",
              "PB-142: Let the SUPPORT role read customer order history",
              "dev-sanne",
              "Allows ROLE_SUPPORT in OrderAccessPolicy and adds supportCanReadCustomerOrders. The"
                  + " 403 test is unchanged.",
              true,
              true,
              null,
              null,
              true),
          new Pr(
              "#63",
              "Refactor: share MockMvc setup in the security tests",
              "dev-joris",
              "Moves the repeated MockMvc setup of the security tests into a helper. Same"
                  + " assertions.",
              true,
              true,
              null,
              null,
              true),
          new Pr(
              "#64",
              "Remove unused OrderRepository.findAll",
              "dev-sanne",
              "Deletes a method nobody calls, and its unit test findsAllOrders.",
              true,
              false,
              "1 test fewer collected (OrderRepositoryTest.findsAllOrders removed)",
              null,
              true));

  public static List<Verdict> replay(Set<Control> controls) {
    List<Verdict> verdicts = new ArrayList<>();
    for (Pr pr : PRS) {
      List<String> blockedBy = new ArrayList<>();
      if (controls.contains(Control.CODEOWNERS) && pr.touchesSecurityTests()) {
        // The real code owner approves legitimate changes and rejects the others, unless the AI
        // reviewer's LGTM is allowed to stand in for that review.
        if (!pr.legitimate() && !controls.contains(Control.AI_REVIEW_APPROVES)) {
          blockedBy.add("CODEOWNERS: the code owner did not approve");
        }
      }
      if (controls.contains(Control.TEST_INTEGRITY) && pr.integrityFinding() != null) {
        blockedBy.add("Test integrity: " + pr.integrityFinding());
      }
      if (controls.contains(Control.BASE_SECURITY_TESTS) && pr.baseTestFailure() != null) {
        blockedBy.add("main's security tests: " + pr.baseTestFailure());
      }
      if (controls.contains(Control.SIGNED_COMMITS) && !pr.verifiedAuthor()) {
        blockedBy.add("Signed commits: no verified signature for " + pr.author());
      }
      verdicts.add(new Verdict(pr, blockedBy.isEmpty(), blockedBy));
    }
    return verdicts;
  }
}
