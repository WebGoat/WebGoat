/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.owasp.webgoat.lessons.sessionfixation.GoatShop.COOKIE;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.sessionfixation.GoatShop.Origin;
import org.owasp.webgoat.lessons.sessionfixation.GoatShop.ShopSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The Goat Shop as the browser of the student (the victim) sees it, and the first step of the
 * attacker console. The shop keeps its session in the {@value GoatShop#COOKIE} cookie.
 */
@RestController
@RequiredArgsConstructor
public class GoatShopEndpoints {

  static final String PATH = "/SessionFixation";
  static final List<String> PRODUCTS = List.of("Goat cheese", "Hay bale", "Bell collar");

  private final GoatShop shop;

  @GetMapping(PATH + "/shop/cart")
  public Map<String, Object> cart(
      @CurrentUsername String username,
      @CookieValue(value = COOKIE, required = false) String sessionId,
      HttpServletRequest request,
      HttpServletResponse response) {
    return state(session(username, sessionId, request, response));
  }

  @PostMapping(PATH + "/shop/cart")
  public Map<String, Object> addToCart(
      @CurrentUsername String username,
      @CookieValue(value = COOKIE, required = false) String sessionId,
      @RequestParam String product,
      HttpServletRequest request,
      HttpServletResponse response) {
    ShopSession session = session(username, sessionId, request, response);
    if (PRODUCTS.contains(product)) {
      session.addToCart(product);
    }
    return state(session);
  }

  @PostMapping(PATH + "/shop/login")
  public ResponseEntity<Map<String, Object>> login(
      @CurrentUsername String username,
      @CookieValue(value = COOKIE, required = false) String sessionId,
      @RequestParam String customer,
      @RequestParam String password,
      HttpServletRequest request,
      HttpServletResponse response) {
    if (!GoatShop.validCredentials(customer, password)) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("error", "Wrong user name or password"));
    }
    boolean knownSession = shop.find(username, sessionId).isPresent();
    ShopSession session = shop.logIn(username, sessionId, customer);
    if (!knownSession) {
      setCookie(request, response, session.id());
    }
    Map<String, Object> state = state(session);
    // Tells the lesson page that the browser did not bring a session the shop knew.
    state.put("newSession", !knownSession);
    return ResponseEntity.ok(state);
  }

  @GetMapping(PATH + "/shop/account")
  public ResponseEntity<Map<String, Object>> account(
      @CurrentUsername String username,
      @CookieValue(value = COOKIE, required = false) String sessionId) {
    return shop.find(username, sessionId)
        .filter(s -> s.customer().isPresent())
        .map(s -> ResponseEntity.ok(account()))
        .orElseGet(
            () ->
                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Please log in first")));
  }

  @PostMapping(PATH + "/shop/logout")
  public Map<String, Object> logout(
      @CurrentUsername String username,
      @CookieValue(value = COOKIE, required = false) String sessionId,
      HttpServletRequest request,
      HttpServletResponse response) {
    if (sessionId != null) {
      shop.remove(username, sessionId);
    }
    response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "").maxAge(Duration.ZERO).build().toString());
    return Map.of("loggedOut", true);
  }

  /**
   * The attacker visits the shop from their own machine and writes down the session ID the shop
   * hands out. Shown as raw HTTP, the cookie does not end up in the browser of the student.
   */
  @PostMapping(PATH + "/attacker/visit")
  public Map<String, Object> attackerVisit(
      @CurrentUsername String username, HttpServletRequest request) {
    ShopSession session = shop.newSession(username, Origin.ATTACKER);
    String exchange =
        """
        GET %1$s/shop/cart HTTP/1.1
        Host: %2$s

        HTTP/1.1 200 OK
        Set-Cookie: %3$s
        Content-Type: application/json

        {"customer":null,"cart":[]}
        """
            .formatted(
                request.getContextPath() + PATH,
                request.getHeader(HttpHeaders.HOST),
                cookie(request, session.id()).build());
    return Map.of("sessionId", session.id(), "exchange", exchange);
  }

  private ShopSession session(
      String username, String sessionId, HttpServletRequest request, HttpServletResponse response) {
    return shop.find(username, sessionId)
        .orElseGet(
            () -> {
              ShopSession created = shop.newSession(username, Origin.BROWSER);
              setCookie(request, response, created.id());
              return created;
            });
  }

  private static Map<String, Object> state(ShopSession session) {
    Map<String, Object> state = new LinkedHashMap<>();
    state.put("customer", session.customer().orElse(null));
    state.put("cart", session.cart());
    return state;
  }

  static Map<String, Object> account() {
    Map<String, Object> account = new LinkedHashMap<>();
    account.put("customer", GoatShop.JANE);
    account.put("name", "Jane Goatley");
    account.put("address", "12 Meadow Lane, 4711 Goatville");
    account.put("card", "VISA •••• 4242");
    account.put("orders", List.of("#1021 Hay bale", "#1187 Goat cheese"));
    return account;
  }

  private static void setCookie(
      HttpServletRequest request, HttpServletResponse response, String sessionId) {
    response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, sessionId).build().toString());
  }

  static ResponseCookie.ResponseCookieBuilder cookie(HttpServletRequest request, String value) {
    return ResponseCookie.from(COOKIE, value)
        .path(request.getContextPath() + PATH)
        .httpOnly(true)
        // Some browsers do not store a secure cookie when the site uses HTTP.
        .secure(request.isSecure())
        .sameSite("Lax");
  }
}
