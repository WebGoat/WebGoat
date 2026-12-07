/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import org.owasp.webgoat.ServerUrlConfig;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.RequestOptions;

import lombok.Getter;

@Getter
public class HttpBasicsLessonPage extends LessonPage {

    private final Locator enterYourName;
    private final Locator code;
    private final Locator goButton;
    private final Locator submitButton;

    public HttpBasicsLessonPage(Page page) {
        super(page);
        enterYourName = page.locator("input[name=\"person\"]");
        code = page.locator("input[name=\"code\"]");
        goButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Go!"));
        submitButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Submit"));
    }

    public Locator getTitle() {
        return getPage()
                .getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("HTTP Basics"));
    }

    public APIResponse requestToExternal(String data, String contentType, String userAgent) {
        var options = RequestOptions.create();
        if (data != null)
            options = options.setData(data);
        if (contentType != null)
            options = options.setHeader("Content-Type", contentType);
        if (userAgent != null)
            options = options.setHeader("User-Agent", userAgent);
        return this.getPage().request().put(ServerUrlConfig.webGoat().url("HttpBasics/external"),
                options);
    }

    public void solveQuiz(boolean correct) {
        Page page = getPage();
        page.waitForSelector("[data-quiz] input[name='question_0_solution']");
        page.locator(".quiz_question[data-question='0'] input[value='1']").check();
        page.locator(".quiz_question[data-question='1'] input[value='2']").check();
        page.locator(".quiz_question[data-question='2'] input[value='0']").check();
        page.locator(".quiz_question[data-question='3'] input[value='1']").check();
        page.locator(".quiz_question[data-question='4'] input[value='2']").check();
        page.locator(".quiz_question[data-question='5'] input[value='3']").check();
        if (!correct) {
            page.locator(".quiz_question[data-question='6'] input[value='2']").check();
        } else {
            page.locator(".quiz_question[data-question='6'] input[value='3']").check();
        }

        page.locator("#quiz-form input[type='SUBMIT']").click();
    }
}
