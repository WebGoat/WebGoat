/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.advanced;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.plugins.LessonTest;

class SqlInjectionAdvancedBlindTest extends LessonTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "4|true",
        "3|false",
        "99|false",
        "4 AND 1=1|true",
        "4 AND 1=2|false",
        "4 AND (SELECT LENGTH(code) FROM staff_coupons) = 9|true",
        "4 AND SUBSTRING((SELECT code FROM staff_coupons),1,1) = 'w'|true",
        "4 AND SUBSTRING((SELECT code FROM staff_coupons),1,1) = 'a'|false",
        "4 AND|false",
        "4'|false"
      })
  void stockCheckOnlyAnswersTrueOrFalse(String id, boolean inStock) throws Exception {
    mockMvc
        .perform(get("/SqlInjectionAdvanced/blind/article").param("id", id))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .string(
                    inStock
                        ? SqlInjectionAdvancedBlindArticle.IN_STOCK
                        : SqlInjectionAdvancedBlindArticle.NOT_FOUND));
  }

  @ParameterizedTest
  @ValueSource(strings = {"wolfpack7", " wolfpack7 "})
  void staffCouponSolvesTheAssignment(String code) throws Exception {
    mockMvc
        .perform(post("/SqlInjectionAdvanced/blind").param("coupon_code", code))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"wolfpack", "WOLFPACK7", "' OR '1'='1", ""})
  void anyOtherCodeDoesNot(String code) throws Exception {
    mockMvc
        .perform(post("/SqlInjectionAdvanced/blind").param("coupon_code", code))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }
}
