/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.advanced;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.sql.SQLException;
import org.owasp.webgoat.container.LessonDataSource;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Solved when the learner submits the staff coupon code, which they can only read through the
 * blind SQL injection in {@link SqlInjectionAdvancedBlindArticle}.
 */
@RestController
@AssignmentHints({
  "SqlInjectionAdvancedBlind1",
  "SqlInjectionAdvancedBlind2",
  "SqlInjectionAdvancedBlind3",
  "SqlInjectionAdvancedBlind4",
  "SqlInjectionAdvancedBlind5"
})
public class SqlInjectionAdvancedBlind implements AssignmentEndpoint {

  private final LessonDataSource dataSource;

  public SqlInjectionAdvancedBlind(LessonDataSource dataSource) {
    this.dataSource = dataSource;
  }

  @PostMapping("/SqlInjectionAdvanced/blind")
  public AttackResult completed(@RequestParam("coupon_code") String couponCode) {
    if (isStaffCoupon(couponCode.strip())) {
      return success(this).feedback("sql-injection.advanced.blind.success").build();
    }
    return failed(this).feedback("sql-injection.advanced.blind.failed").build();
  }

  private boolean isStaffCoupon(String couponCode) {
    try (var connection = dataSource.getConnection();
        var statement =
            connection.prepareStatement("SELECT code FROM staff_coupons WHERE code = ?")) {
      statement.setString(1, couponCode);
      try (var resultSet = statement.executeQuery()) {
        return resultSet.next();
      }
    } catch (SQLException e) {
      return false;
    }
  }
}
