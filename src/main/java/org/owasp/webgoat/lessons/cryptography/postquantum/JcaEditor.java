/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.AsymmetricKey;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.NamedParameterSpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs the Java code of the signing editor without compiling or executing it. It reads a small
 * part of Java: declarations, method calls and string concatenation, on a fixed list of JCA types
 * ({@link Signature}, {@link MessageDigest}, {@link Base64}, keys, strings and byte arrays). Each
 * call is carried out by WebGoat itself, so a student can try algorithms, but cannot run any other
 * code on the server. Anything else is reported as not supported, with its line.
 */
final class JcaEditor {

  static final int MAX_CODE_LENGTH = 5_000;
  static final int MAX_STATEMENTS = 60;
  static final int MAX_OUTPUT_LENGTH = 20_000;
  private static final int MAX_NAME_LENGTH = 100;

  private static final Set<String> TYPES =
      Set.of(
          "var",
          "String",
          "Signature",
          "MessageDigest",
          "PrivateKey",
          "PublicKey",
          "int",
          "boolean",
          "byte");

  private static final Set<String> KEYWORDS =
      Set.of(
          "new", "import", "class", "for", "while", "do", "if", "else", "switch", "try", "catch",
          "throw", "return", "this", "super", "static", "public", "private", "void", "package",
          "instanceof", "synchronized", "assert");

  /**
   * The result of a run: what was printed, and the first error with its line, if any. The
   * explanation is WebGoat's own note on an error whose Java message does not say much.
   */
  record Result(List<String> output, String error, Integer line, String explanation) {}

  /** A problem in the code, reported like the Java compiler or the exception would. */
  static final class EditorException extends RuntimeException {
    private final int line;
    private final String explanation;

    EditorException(int line, String message) {
      this(line, message, null);
    }

    EditorException(int line, String message, String explanation) {
      super(message);
      this.line = line;
      this.explanation = explanation;
    }

    String explanation() {
      return explanation;
    }

    int line() {
      return line;
    }
  }

  private enum Kind {
    IDENT,
    STRING,
    NUMBER,
    SYMBOL,
    END
  }

  private record Token(Kind kind, String text, int line) {
    boolean is(String symbol) {
      return (kind == Kind.SYMBOL || kind == Kind.IDENT) && text.equals(symbol);
    }
  }

  /** A class name such as {@code Signature} or {@code System.out}, used for static calls. */
  private record StaticName(String name) {}

  /** {@code System.out}. */
  private record Console() {}

  private final Map<String, Object> variables = new HashMap<>();
  private final List<String> output = new ArrayList<>();
  private int outputLength;
  private List<Token> tokens;
  private int position;

  private JcaEditor(PrivateKey privateKey, PublicKey publicKey, String challenge) {
    variables.put("privateKey", privateKey);
    variables.put("publicKey", publicKey);
    variables.put("challenge", challenge);
  }

  static Result run(String code, PrivateKey privateKey, PublicKey publicKey, String challenge) {
    var editor = new JcaEditor(privateKey, publicKey, challenge);
    try {
      if (code.length() > MAX_CODE_LENGTH) {
        throw new EditorException(1, "the code is too long for this editor");
      }
      editor.tokens = tokenize(code);
      editor.program();
      return new Result(editor.output, null, null, null);
    } catch (EditorException e) {
      return new Result(editor.output, e.getMessage(), e.line(), e.explanation());
    }
  }

  // ---------------------------------------------------------------- tokens

  private static List<Token> tokenize(String code) {
    var result = new ArrayList<Token>();
    int line = 1;
    int i = 0;
    while (i < code.length()) {
      char c = code.charAt(i);
      if (c == '\n') {
        line++;
        i++;
      } else if (Character.isWhitespace(c)) {
        i++;
      } else if (code.startsWith("//", i)) {
        while (i < code.length() && code.charAt(i) != '\n') {
          i++;
        }
      } else if (code.startsWith("/*", i)) {
        int end = code.indexOf("*/", i + 2);
        if (end < 0) {
          throw new EditorException(line, "unclosed comment");
        }
        line += (int) code.substring(i, end).chars().filter(ch -> ch == '\n').count();
        i = end + 2;
      } else if (c == '"') {
        var text = new StringBuilder();
        int start = line;
        i++;
        while (true) {
          if (i >= code.length() || code.charAt(i) == '\n') {
            throw new EditorException(start, "unclosed string literal");
          }
          char s = code.charAt(i);
          if (s == '"') {
            i++;
            break;
          }
          if (s == '\\' && i + 1 < code.length()) {
            char escaped = code.charAt(i + 1);
            text.append(
                switch (escaped) {
                  case 'n' -> '\n';
                  case 't' -> '\t';
                  case 'r' -> '\r';
                  case '"', '\\' -> escaped;
                  default -> throw new EditorException(line, "illegal escape character");
                });
            i += 2;
          } else {
            text.append(s);
            i++;
          }
        }
        result.add(new Token(Kind.STRING, text.toString(), start));
      } else if (Character.isJavaIdentifierStart(c)) {
        int start = i;
        while (i < code.length() && Character.isJavaIdentifierPart(code.charAt(i))) {
          i++;
        }
        result.add(new Token(Kind.IDENT, code.substring(start, i), line));
      } else if (Character.isDigit(c)) {
        int start = i;
        while (i < code.length() && Character.isDigit(code.charAt(i))) {
          i++;
        }
        if (i - start > 9) {
          throw new EditorException(line, "integer number too large");
        }
        result.add(new Token(Kind.NUMBER, code.substring(start, i), line));
      } else if (".(),+=;[]".indexOf(c) >= 0) {
        result.add(new Token(Kind.SYMBOL, String.valueOf(c), line));
        i++;
      } else {
        throw new EditorException(line, "'" + c + "' is not supported in this editor");
      }
    }
    result.add(new Token(Kind.END, "", line));
    return result;
  }

  private Token peek() {
    return tokens.get(position);
  }

  private Token peek(int ahead) {
    return tokens.get(Math.min(position + ahead, tokens.size() - 1));
  }

  private Token next() {
    var token = tokens.get(position);
    if (token.kind() != Kind.END) {
      position++;
    }
    return token;
  }

  private void expect(String symbol) {
    var token = peek();
    if (!token.is(symbol)) {
      throw new EditorException(lineOf(token), "'" + symbol + "' expected");
    }
    next();
  }

  private int lineOf(Token token) {
    // A missing ';' is reported at the end of the statement, as javac does.
    if (token.kind() == Kind.END && position > 0) {
      return tokens.get(position - 1).line();
    }
    return token.line();
  }

  // ---------------------------------------------------------------- statements

  private void program() {
    int statements = 0;
    while (peek().kind() != Kind.END) {
      if (peek().is(";")) {
        next();
        continue;
      }
      if (++statements > MAX_STATEMENTS) {
        throw new EditorException(peek().line(), "too many statements for this editor");
      }
      statement();
    }
  }

  private void statement() {
    var first = peek();
    if (first.kind() == Kind.IDENT && TYPES.contains(first.text()) && isDeclaration()) {
      declaration();
    } else if (first.kind() == Kind.IDENT && peek(1).is("=")) {
      next();
      next();
      if (!variables.containsKey(first.text())) {
        throw new EditorException(first.line(), "cannot find symbol: variable " + first.text());
      }
      variables.put(first.text(), expression());
    } else {
      expression();
    }
    expect(";");
  }

  /** {@code var x =}, {@code String x =} or {@code byte[] x =}. */
  private boolean isDeclaration() {
    int ahead = peek().is("byte") ? 3 : 1;
    if (peek().is("byte") && !(peek(1).is("[") && peek(2).is("]"))) {
      return false;
    }
    return peek(ahead).kind() == Kind.IDENT && peek(ahead + 1).is("=");
  }

  private void declaration() {
    var type = next();
    if (type.is("byte")) {
      next();
      next();
    }
    var name = next();
    if (variables.containsKey(name.text())) {
      throw new EditorException(
          name.line(), "variable " + name.text() + " is already defined in this code");
    }
    expect("=");
    var value = expression();
    if (!type.is("var") && !fits(type.text(), value)) {
      throw new EditorException(
          name.line(),
          "incompatible types: " + typeName(value) + " cannot be converted to " + type.text()
              + (type.is("byte") ? "[]" : ""));
    }
    variables.put(name.text(), value);
  }

  private static boolean fits(String type, Object value) {
    return switch (type) {
      case "String" -> value instanceof String;
      case "Signature" -> value instanceof Signature;
      case "MessageDigest" -> value instanceof MessageDigest;
      case "PrivateKey" -> value instanceof PrivateKey;
      case "PublicKey" -> value instanceof PublicKey;
      case "int" -> value instanceof Integer;
      case "boolean" -> value instanceof Boolean;
      case "byte" -> value instanceof byte[];
      default -> false;
    };
  }

  // ---------------------------------------------------------------- expressions

  private Object expression() {
    var line = peek().line();
    var value = term();
    while (peek().is("+")) {
      next();
      var right = term();
      if (value instanceof Integer a && right instanceof Integer b) {
        value = a + b;
      } else if (value instanceof String || right instanceof String) {
        var left = show(value);
        var added = show(right);
        if (left.length() + added.length() > MAX_OUTPUT_LENGTH) {
          throw new EditorException(line, "the text is too long for this editor");
        }
        value = left + added;
      } else {
        throw new EditorException(
            line, "bad operand types for +: " + typeName(value) + " and " + typeName(right));
      }
    }
    return value;
  }

  private Object term() {
    var value = primary();
    while (peek().is(".")) {
      next();
      var member = next();
      if (member.kind() != Kind.IDENT) {
        throw new EditorException(member.line(), "<identifier> expected");
      }
      if (peek().is("(")) {
        value = call(value, member, arguments());
      } else {
        value = field(value, member);
      }
    }
    return value;
  }

  private List<Object> arguments() {
    expect("(");
    var values = new ArrayList<>();
    if (!peek().is(")")) {
      values.add(expression());
      while (peek().is(",")) {
        next();
        values.add(expression());
      }
    }
    expect(")");
    return values;
  }

  private Object primary() {
    var token = next();
    return switch (token.kind()) {
      case STRING -> token.text();
      case NUMBER -> Integer.parseInt(token.text());
      case SYMBOL -> {
        if (token.is("(")) {
          var value = expression();
          expect(")");
          yield value;
        }
        throw new EditorException(token.line(), "illegal start of expression");
      }
      case END -> throw new EditorException(lineOf(token), "';' expected");
      case IDENT -> identifier(token);
    };
  }

  private Object identifier(Token token) {
    var name = token.text();
    if (KEYWORDS.contains(name)) {
      throw new EditorException(token.line(), "'" + name + "' is not supported in this editor");
    }
    if (peek().is("(")) {
      if (name.equals("print") || name.equals("println")) {
        print(token, arguments());
        return null;
      }
      throw new EditorException(token.line(), "cannot find symbol: method " + name);
    }
    if (variables.containsKey(name)) {
      return variables.get(name);
    }
    return switch (name) {
      case "UTF_8" -> StandardCharsets.UTF_8;
      case "true" -> Boolean.TRUE;
      case "false" -> Boolean.FALSE;
      case "Signature", "MessageDigest", "Base64", "StandardCharsets", "System", "HexFormat" ->
          new StaticName(name);
      default -> throw new EditorException(token.line(), "cannot find symbol: " + name);
    };
  }

  private Object field(Object target, Token member) {
    var name = member.text();
    if (target instanceof byte[] bytes && name.equals("length")) {
      return bytes.length;
    }
    if (target instanceof StaticName(String type)) {
      if (type.equals("System") && name.equals("out")) {
        return new Console();
      }
      if (type.equals("StandardCharsets")) {
        switch (name) {
          case "UTF_8":
            return StandardCharsets.UTF_8;
          case "US_ASCII":
            return StandardCharsets.US_ASCII;
          case "ISO_8859_1":
            return StandardCharsets.ISO_8859_1;
          default:
            break;
        }
      }
    }
    throw unsupported(member, target, name);
  }

  // ---------------------------------------------------------------- calls

  private Object call(Object target, Token member, List<Object> args) {
    var name = member.text();
    try {
      return switch (target) {
        case StaticName(String type) -> staticCall(member, type, name, args);
        case Console console -> {
          if (name.equals("println") || name.equals("print")) {
            print(member, args);
            yield null;
          }
          throw unsupported(member, target, name);
        }
        case Signature signature -> signatureCall(member, signature, name, args);
        case MessageDigest digest -> digestCall(member, digest, name, args);
        case Key key -> keyCall(member, key, name, args);
        case String text -> stringCall(member, text, name, args);
        case Base64.Encoder encoder when name.equals("encodeToString") -> {
          yield encoder.encodeToString(bytes(member, args, 0, "encodeToString"));
        }
        case HexFormat hex when name.equals("formatHex") -> {
          yield hex.formatHex(bytes(member, args, 0, "formatHex"));
        }
        case null -> throw new EditorException(member.line(), "NullPointerException");
        default -> throw unsupported(member, target, name);
      };
    } catch (GeneralSecurityException e) {
      throw new EditorException(member.line(), e.getClass().getName() + ": " + e.getMessage());
    } catch (IllegalArgumentException | IllegalStateException e) {
      throw new EditorException(member.line(), e.getClass().getName() + ": " + e.getMessage());
    }
  }

  private Object staticCall(Token member, String type, String name, List<Object> args)
      throws GeneralSecurityException {
    return switch (type + "." + name) {
      case "Signature.getInstance" -> Signature.getInstance(algorithm(member, args));
      case "MessageDigest.getInstance" -> MessageDigest.getInstance(algorithm(member, args));
      case "Base64.getEncoder" -> {
        arity(member, args, 0);
        yield Base64.getEncoder();
      }
      case "HexFormat.of" -> {
        arity(member, args, 0);
        yield HexFormat.of();
      }
      default -> throw unsupported(member, new StaticName(type), name);
    };
  }

  private Object signatureCall(Token member, Signature signature, String name, List<Object> args)
      throws GeneralSecurityException {
    switch (name) {
      case "initSign" -> {
        arity(member, args, 1);
        if (!(args.getFirst() instanceof PrivateKey key)) {
          throw incompatible(member, args.getFirst(), "PrivateKey");
        }
        try {
          signature.initSign(key);
        } catch (InvalidKeyException e) {
          throw keyMismatch(member, signature, key, e);
        }
        return null;
      }
      case "initVerify" -> {
        arity(member, args, 1);
        if (!(args.getFirst() instanceof PublicKey key)) {
          throw incompatible(member, args.getFirst(), "PublicKey");
        }
        try {
          signature.initVerify(key);
        } catch (InvalidKeyException e) {
          throw keyMismatch(member, signature, key, e);
        }
        return null;
      }
      case "update" -> {
        signature.update(bytes(member, args, 0, name));
        return null;
      }
      case "sign" -> {
        arity(member, args, 0);
        return signature.sign();
      }
      case "verify" -> {
        return signature.verify(bytes(member, args, 0, name));
      }
      case "getAlgorithm" -> {
        arity(member, args, 0);
        return signature.getAlgorithm();
      }
      default -> throw unsupported(member, signature, name);
    }
  }

  private Object digestCall(Token member, MessageDigest digest, String name, List<Object> args) {
    switch (name) {
      case "update" -> {
        digest.update(bytes(member, args, 0, name));
        return null;
      }
      case "digest" -> {
        return args.isEmpty() ? digest.digest() : digest.digest(bytes(member, args, 0, name));
      }
      case "getAlgorithm" -> {
        arity(member, args, 0);
        return digest.getAlgorithm();
      }
      case "getDigestLength" -> {
        arity(member, args, 0);
        return digest.getDigestLength();
      }
      default -> throw unsupported(member, digest, name);
    }
  }

  private Object keyCall(Token member, Key key, String name, List<Object> args) {
    arity(member, args, 0);
    return switch (name) {
      case "getEncoded" -> key.getEncoded();
      case "getAlgorithm" -> key.getAlgorithm();
      case "getFormat" -> key.getFormat();
      default -> throw unsupported(member, key, name);
    };
  }

  private Object stringCall(Token member, String text, String name, List<Object> args) {
    switch (name) {
      case "getBytes" -> {
        if (args.isEmpty()) {
          return text.getBytes(StandardCharsets.UTF_8);
        }
        arity(member, args, 1);
        if (args.getFirst() instanceof Charset charset) {
          return text.getBytes(charset);
        }
        if (args.getFirst() instanceof String charsetName) {
          return text.getBytes(charset(member, charsetName));
        }
        throw incompatible(member, args.getFirst(), "Charset");
      }
      case "length" -> {
        arity(member, args, 0);
        return text.length();
      }
      case "trim" -> {
        arity(member, args, 0);
        return text.trim();
      }
      case "strip" -> {
        arity(member, args, 0);
        return text.strip();
      }
      default -> throw unsupported(member, text, name);
    }
  }

  private static Charset charset(Token member, String name) {
    return switch (name.toUpperCase(java.util.Locale.ROOT)) {
      case "UTF-8", "UTF8" -> StandardCharsets.UTF_8;
      case "US-ASCII", "ASCII" -> StandardCharsets.US_ASCII;
      case "ISO-8859-1" -> StandardCharsets.ISO_8859_1;
      default ->
          throw new EditorException(
              member.line(), "java.io.UnsupportedEncodingException: " + name);
    };
  }

  // ---------------------------------------------------------------- helpers

  private void print(Token token, List<Object> args) {
    if (args.size() > 1) {
      throw new EditorException(token.line(), "print takes one value");
    }
    var text = args.isEmpty() ? "" : show(args.getFirst());
    outputLength += text.length();
    if (outputLength > MAX_OUTPUT_LENGTH) {
      throw new EditorException(token.line(), "too much output for this editor");
    }
    output.add(text);
  }

  /** How Java would print a value. */
  private static String show(Object value) {
    if (value instanceof byte[] bytes) {
      return "[B@" + Integer.toHexString(System.identityHashCode(bytes));
    }
    return String.valueOf(value);
  }

  private static String algorithm(Token member, List<Object> args) {
    arity(member, args, 1);
    if (!(args.getFirst() instanceof String name)) {
      throw incompatible(member, args.getFirst(), "String");
    }
    if (name.length() > MAX_NAME_LENGTH) {
      throw new EditorException(member.line(), "the algorithm name is too long");
    }
    return name;
  }

  private static byte[] bytes(Token member, List<Object> args, int index, String method) {
    arity(member, args, index + 1);
    if (args.get(index) instanceof byte[] bytes) {
      return bytes;
    }
    throw new EditorException(
        member.line(),
        "incompatible types: "
            + typeName(args.get(index))
            + " cannot be converted to byte[] in "
            + method
            + "(...)");
  }

  private static void arity(Token member, List<Object> args, int count) {
    if (args.size() != count) {
      throw new EditorException(
          member.line(),
          member.text() + "(...) takes " + count + " argument" + (count == 1 ? "" : "s"));
    }
  }

  private static EditorException incompatible(Token member, Object value, String expected) {
    return new EditorException(
        member.line(),
        "incompatible types: " + typeName(value) + " cannot be converted to " + expected);
  }

  /** The JDK only says it has no provider for the key; tell which key it is. */
  private static EditorException keyMismatch(
      Token member, Signature signature, Key key, InvalidKeyException e) {
    var keyName =
        key instanceof AsymmetricKey asymmetric
                && asymmetric.getParams() instanceof NamedParameterSpec named
            ? named.getName()
            : key.getAlgorithm();
    var algorithm = signature.getAlgorithm();
    var explanation =
        algorithm.startsWith(key.getAlgorithm())
            ? "The key of your session is an %s key; %s is a different parameter set."
                .formatted(keyName, algorithm)
            : "The key of your session is an %s key, and a %s signature cannot use it."
                .formatted(keyName, algorithm);
    return new EditorException(
        member.line(), e.getClass().getName() + ": " + e.getMessage(), explanation);
  }

  private static EditorException unsupported(Token member, Object target, String name) {
    return new EditorException(
        member.line(), typeName(target) + "." + name + " is not supported in this editor");
  }

  private static String typeName(Object value) {
    return switch (value) {
      case null -> "void";
      case StaticName(String name) -> name;
      case Console console -> "System.out";
      case byte[] bytes -> "byte[]";
      case PrivateKey key -> "PrivateKey";
      case PublicKey key -> "PublicKey";
      case Signature signature -> "Signature";
      case MessageDigest digest -> "MessageDigest";
      case Base64.Encoder encoder -> "Base64.Encoder";
      case Charset charset -> "Charset";
      case Integer number -> "int";
      default -> value.getClass().getSimpleName();
    };
  }
}
