/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.GeneralSecurityException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JcaEditorTest {

  private static MlDsaChallenge challenge;

  @BeforeAll
  static void createKey() throws GeneralSecurityException {
    challenge = MlDsaChallenge.create();
  }

  private static JcaEditor.Result run(String code) {
    var keys = challenge.keyPair();
    return JcaEditor.run(code, keys.getPrivate(), keys.getPublic(), challenge.challenge());
  }

  private static String sign(String algorithm, String data) {
    return """
        var signer = Signature.getInstance("%s");
        signer.initSign(privateKey);
        signer.update(%s);
        byte[] signature = signer.sign();
        System.out.println(Base64.getEncoder().encodeToString(signature));
        """
        .formatted(algorithm, data);
  }

  @Test
  @DisplayName("the RSA code of Cryptographic Basics fails on the ML-DSA key, at the initSign line")
  void rsaAlgorithmWithMlDsaKey() {
    var result = run(sign("SHA256withRSA", "challenge.getBytes(StandardCharsets.UTF_8)"));

    assertThat(result.error()).startsWith("java.security.InvalidKeyException");
    assertThat(result.line()).isEqualTo(2);
    assertThat(result.explanation())
        .isEqualTo(
            "The key of your session is an ML-DSA-65 key, and a SHA256withRSA signature cannot"
                + " use it.");
  }

  @ParameterizedTest
  @ValueSource(strings = {"ML-DSA-44", "ML-DSA-87"})
  @DisplayName("another ML-DSA parameter set is explained as such")
  void otherParameterSet(String algorithm) {
    var result = run(sign(algorithm, "challenge.getBytes(UTF_8)"));

    assertThat(result.line()).isEqualTo(2);
    assertThat(result.explanation())
        .isEqualTo(
            "The key of your session is an ML-DSA-65 key; "
                + algorithm
                + " is a different parameter set.");
  }

  @ParameterizedTest
  @ValueSource(strings = {"ML-DSA", "ML-DSA-65"})
  @DisplayName("ML-DSA over the challenge gives a signature that solves the assignment")
  void mlDsaSignsTheChallenge(String algorithm) {
    var result = run(sign(algorithm, "challenge.getBytes(StandardCharsets.UTF_8)"));

    assertThat(result.error()).isNull();
    assertThat(challenge.verify(result.output().getFirst())).isTrue();
  }

  @Test
  @DisplayName("hashing first, as for RSA, gives a valid signature over the wrong message")
  void hashThenSign() {
    var code =
        """
        var digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(challenge.getBytes(UTF_8));
        """
            + sign("ML-DSA", "hash");

    var result = run(code);

    assertThat(result.error()).isNull();
    assertThat(challenge.verify(result.output().getFirst())).isFalse();
  }

  @Test
  @DisplayName("a newline after the challenge is signed too")
  void trailingNewline() {
    var result = run(sign("ML-DSA", "(challenge + \"\\n\").getBytes(UTF_8)"));

    assertThat(challenge.verify(result.output().getFirst())).isFalse();
  }

  @Test
  @DisplayName("the size of the public key and other values can be printed")
  void printValues() {
    var result =
        run(
            """
            // comments are fine
            System.out.println(publicKey.getEncoded().length);
            print("algorithm: " + privateKey.getAlgorithm());
            /* and block comments */ int size = challenge.length() + 1;
            println(size);
            """);

    assertThat(result.error()).isNull();
    assertThat(result.output())
        .containsExactly(
            String.valueOf(MlDsaChallenge.ENCODED_PUBLIC_KEY_SIZE),
            "algorithm: ML-DSA",
            String.valueOf(challenge.challenge().length() + 1));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Runtime.getRuntime().exec(\"id\");",
        "new java.io.File(\"/etc/passwd\");",
        "Class.forName(\"java.lang.Runtime\");",
        "System.exit(0);",
        "challenge.getClass().getClassLoader();",
        "import java.io.*;",
        "for (;;) { }",
        "var x = Signature.class;"
      })
  @DisplayName("anything outside the JCA subset is refused, nothing runs")
  void refusesOtherCode(String code) {
    var result = run(code);

    assertThat(result.error()).isNotNull();
    assertThat(result.line()).isEqualTo(1);
    assertThat(result.output()).isEmpty();
  }

  @Test
  @DisplayName("errors carry the line, like the compiler does")
  void missingSemicolon() {
    var result = run("var a = \"x\";\nprint(a)\n");

    assertThat(result.error()).isEqualTo("';' expected");
    assertThat(result.line()).isEqualTo(2);
  }

  @Test
  @DisplayName("output before an error is kept")
  void outputBeforeError() {
    var result = run("print(\"before\");\nprint(missing);");

    assertThat(result.output()).containsExactly("before");
    assertThat(result.error()).contains("missing");
    assertThat(result.line()).isEqualTo(2);
  }

  @Test
  @DisplayName("the size of the code, the statements and the output are bounded")
  void limits() {
    assertThat(run("print(1);".repeat(1_000)).error()).contains("too long");
    assertThat(run("print(1);".repeat(JcaEditor.MAX_STATEMENTS + 1)).error())
        .contains("too many statements");
    var doubled = "var a = \"xxxxxxxxxx\";\n" + "a = a + a;\n".repeat(10);
    assertThat(run(doubled + "print(a);\nprint(a);").error()).contains("too much output");
    assertThat(run(doubled + "a = a + a;\na = a + a;").error()).contains("text is too long");
  }

  @Test
  @DisplayName("a variable cannot be declared twice or used before it exists")
  void variables() {
    assertThat(run("var a = 1;\nvar a = 2;").error()).contains("already defined");
    assertThat(run("b = 1;").error()).contains("cannot find symbol");
    assertThat(run("String s = 1;").error()).contains("incompatible types");
  }
}
