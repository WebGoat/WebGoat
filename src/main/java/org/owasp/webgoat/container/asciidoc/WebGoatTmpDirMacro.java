/*
 * SPDX-FileCopyrightText: Copyright © 2018 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.asciidoc;

import java.util.Map;
import org.asciidoctor.ast.PhraseNode;
import org.asciidoctor.ast.StructuralNode;
import org.asciidoctor.extension.InlineMacroProcessor;

public class WebGoatTmpDirMacro extends InlineMacroProcessor {

  public WebGoatTmpDirMacro(String macroName) {
    super(macroName);
  }

  public WebGoatTmpDirMacro(String macroName, Map<String, Object> config) {
    super(macroName, config);
  }

  @Override
  public PhraseNode process(
      StructuralNode structuralNode, String target, Map<String, Object> attributes) {
    var env = EnvironmentExposure.getEnv().getProperty("webgoat.server.directory");
    // The lessons put a path directly after this directory.
    if (env != null && !env.endsWith("/") && !env.endsWith("\\")) {
      env += "/";
    }

    // see
    // https://discuss.asciidoctor.org/How-to-create-inline-macro-producing-HTML-In-AsciidoctorJ-td8313.html for why quoted is used
    return createPhraseNode(structuralNode, "quoted", env);
  }
}
