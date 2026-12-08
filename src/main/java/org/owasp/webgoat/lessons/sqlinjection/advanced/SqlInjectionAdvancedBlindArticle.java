/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.advanced;

import java.sql.SQLException;
import org.owasp.webgoat.container.LessonDataSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The stock check of the shop in the blind SQL injection assignment. The article id is
 * concatenated into the query on purpose. The response only says whether the article is in
 * stock, and a broken query looks like an article that is not in stock, so the learner can only
 * ask the database true or false questions.
 */
@RestController
public class SqlInjectionAdvancedBlindArticle {

  record Stock(boolean inStock) {}

  private final LessonDataSource dataSource;

  public SqlInjectionAdvancedBlindArticle(LessonDataSource dataSource) {
    this.dataSource = dataSource;
  }

  @GetMapping("/SqlInjectionAdvanced/blind/article")
  public Stock inStock(@RequestParam String id) {
    var query = "SELECT name FROM articles WHERE in_stock = true AND article_id = " + id;
    try (var connection = dataSource.getConnection();
        var statement = connection.createStatement();
        var resultSet = statement.executeQuery(query)) {
      return new Stock(resultSet.next());
    } catch (SQLException e) {
      return new Stock(false);
    }
  }
}
