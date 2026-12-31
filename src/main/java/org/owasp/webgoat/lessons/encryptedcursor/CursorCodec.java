/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.owasp.webgoat.lessons.encryptedcursor.TicketSearch.Cursor;

/** Turns a cursor into the text a client gets, in the three versions the learner attacks. */
interface CursorCodec {

  int NONCE_BYTES = 12;
  int SALT_BYTES = 16;
  int KEY_BYTES = 32;
  int TAG_BYTES = 16;
  SecureRandom RANDOM = new SecureRandom();
  Pattern CURSOR = Pattern.compile("\\{\"after\":\"([^\"\\\\]*)\",\"id\":(\\d{1,9})}");

  String encode(Cursor cursor);

  /** Empty when the server did not issue this cursor. */
  Optional<Cursor> decode(String value);

  /** Assignment 1: readable for everyone. */
  static CursorCodec plain() {
    return new CursorCodec() {
      @Override
      public String encode(Cursor cursor) {
        return toBase64(plaintext(cursor));
      }

      @Override
      public Optional<Cursor> decode(String value) {
        return fromBase64(value).flatMap(CursorCodec::parse);
      }
    };
  }

  /**
   * Assignment 2: AES-GCM with one key for every cursor. Only 3 of the 12 nonce bytes are random, so
   * the nonce repeats after a few thousand cursors.
   */
  static CursorCodec shortNonce(byte[] key) {
    return new CursorCodec() {
      @Override
      public String encode(Cursor cursor) {
        byte[] nonce = shortRandomNonce();
        return toBase64(concat(nonce, encrypt(key, nonce, plaintext(cursor), "")));
      }

      @Override
      public Optional<Cursor> decode(String value) {
        return fromBase64(value)
            .filter(raw -> raw.length > NONCE_BYTES + TAG_BYTES)
            .flatMap(raw -> decrypt(key, slice(raw, 0, NONCE_BYTES), rest(raw, NONCE_BYTES), ""))
            .flatMap(CursorCodec::parse);
      }
    };
  }

  /**
   * Assignment 3: encrypted the right way. Every cursor has its own key, derived from the main key
   * and a random salt, and only works for the user it was made for.
   */
  static CursorCodec keyPerCursor(byte[] mainKey, String username) {
    return new CursorCodec() {
      @Override
      public String encode(Cursor cursor) {
        byte[] salt = randomBytes(SALT_BYTES);
        byte[] key = deriveKey(mainKey, salt);
        return toBase64(
            concat(salt, encrypt(key, new byte[NONCE_BYTES], plaintext(cursor), username)));
      }

      @Override
      public Optional<Cursor> decode(String value) {
        return fromBase64(value)
            .filter(raw -> raw.length > SALT_BYTES + TAG_BYTES)
            .flatMap(
                raw ->
                    decrypt(
                        deriveKey(mainKey, slice(raw, 0, SALT_BYTES)),
                        new byte[NONCE_BYTES],
                        rest(raw, SALT_BYTES),
                        username))
            .flatMap(CursorCodec::parse);
      }
    };
  }

  /** One version byte and an 8-byte database id, which never change, and 3 random bytes. */
  static byte[] shortRandomNonce() {
    return ByteBuffer.allocate(NONCE_BYTES)
        .put((byte) 1)
        .put("goatdesk".getBytes(StandardCharsets.US_ASCII))
        .put(randomBytes(3))
        .array();
  }

  static byte[] randomBytes(int length) {
    byte[] bytes = new byte[length];
    RANDOM.nextBytes(bytes);
    return bytes;
  }

  static byte[] deriveKey(byte[] mainKey, byte[] salt) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(mainKey, "HmacSHA256"));
      return mac.doFinal(salt);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  static byte[] encrypt(byte[] key, byte[] nonce, byte[] plaintext, String boundTo) {
    try {
      return cipher(Cipher.ENCRYPT_MODE, key, nonce, boundTo).doFinal(plaintext);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  static Optional<byte[]> decrypt(byte[] key, byte[] nonce, byte[] ciphertext, String boundTo) {
    try {
      return Optional.of(cipher(Cipher.DECRYPT_MODE, key, nonce, boundTo).doFinal(ciphertext));
    } catch (GeneralSecurityException e) {
      return Optional.empty();
    }
  }

  private static Cipher cipher(int mode, byte[] key, byte[] nonce, String boundTo)
      throws GeneralSecurityException {
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    cipher.init(
        mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BYTES * Byte.SIZE, nonce));
    cipher.updateAAD(boundTo.getBytes(StandardCharsets.UTF_8));
    return cipher;
  }

  static byte[] plaintext(Cursor cursor) {
    return "{\"after\":\"%s\",\"id\":%d}"
        .formatted(cursor.after(), cursor.id())
        .getBytes(StandardCharsets.UTF_8);
  }

  private static Optional<Cursor> parse(byte[] plaintext) {
    var matcher = CURSOR.matcher(new String(plaintext, StandardCharsets.UTF_8));
    return matcher.matches()
        ? Optional.of(new Cursor(matcher.group(1), Long.parseLong(matcher.group(2))))
        : Optional.empty();
  }

  private static String toBase64(byte[] raw) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
  }

  private static Optional<byte[]> fromBase64(String value) {
    try {
      return Optional.of(Base64.getUrlDecoder().decode(value));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static byte[] concat(byte[] first, byte[] second) {
    return ByteBuffer.allocate(first.length + second.length).put(first).put(second).array();
  }

  private static byte[] slice(byte[] raw, int from, int to) {
    return Arrays.copyOfRange(raw, from, to);
  }

  private static byte[] rest(byte[] raw, int from) {
    return slice(raw, from, raw.length);
  }
}
