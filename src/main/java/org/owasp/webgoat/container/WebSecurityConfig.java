/*
 * SPDX-FileCopyrightText: Copyright © 2016 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import org.owasp.webgoat.container.events.ShellEvents;
import lombok.AllArgsConstructor;
import org.owasp.webgoat.container.users.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Security configuration for WebGoat. */
@Configuration
@AllArgsConstructor
@EnableWebSecurity
public class WebSecurityConfig {

  private final UserService userDetailsService;
  private final ShellEvents shellEvents;

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/favicon.ico",
                        "/css/**",
                        "/images/**",
                        "/js/**",
                        "/webjars/**",
                        "/proxy.pac",
                        "/registration",
                        "/register.mvc",
                        "/.well-known/acme-challenge/**",
                        "/actuator/**")
                    .permitAll()
                    // Lessons deliver mail by POSTing to the mailbox over HTTP (RestTemplate),
                    // which carries no session, so the receiving endpoint must be public. Reading
                    // the mailbox (GET /mail) stays authenticated so users only see their own mail.
                    .requestMatchers(HttpMethod.POST, "/mail")
                    .permitAll()
                    // The prompt injection lesson's MCP server is called by the learner's own AI
                    // assistant, which carries no session. A per-user token in the path
                    // identifies the learner instead.
                    .requestMatchers("/PromptInjection/mcp/**")
                    .permitAll()
                    // Same for the MCP configuration trust lesson's optional page: the learner's
                    // assistant connects from a local .mcp.json and has no WebGoat session.
                    .requestMatchers("/McpConfigTrust/mcp/**")
                    .permitAll()
                    // Administration endpoints: restricted to WEBGOAT_ADMIN only.
                    .requestMatchers("/service/admin/**")
                    .hasAuthority("WEBGOAT_ADMIN")
                    .anyRequest()
                    .authenticated())
        .formLogin(
            login ->
                login
                    .loginPage("/login")
                    .defaultSuccessUrl("/welcome.mvc", true)
                    .usernameParameter("username")
                    .passwordParameter("password")
                    .permitAll())
        .oauth2Login(
            oidc -> {
              oidc.defaultSuccessUrl("/login-oauth.mvc");
              oidc.loginPage("/login");
            })
        .logout(
            logout ->
                logout
                    // The open pages of the user stop listening for events.
                    .addLogoutHandler(
                        (request, response, authentication) -> {
                          if (authentication != null) {
                            shellEvents.close(authentication.getName());
                          }
                        })
                    .deleteCookies("JSESSIONID")
                    .invalidateHttpSession(true))
        .csrf(AbstractHttpConfigurer::disable)
        .headers(AbstractHttpConfigurer::disable)
        .exceptionHandling(
            handling ->
                handling.authenticationEntryPoint(new AjaxAuthenticationEntryPoint("/login")))
        .build();
  }

  @Autowired
  public void configureGlobal(AuthenticationManagerBuilder auth) throws Exception {
    auth.userDetailsService(userDetailsService);
  }

  @Bean
  @Primary
  public UserDetailsService userDetailsServiceBean() {
    return userDetailsService;
  }

  @Bean
  public AuthenticationManager authenticationManager(
      AuthenticationConfiguration authenticationConfiguration) throws Exception {
    return authenticationConfiguration.getAuthenticationManager();
  }

  @Bean
  public NoOpPasswordEncoder passwordEncoder() {
    return (NoOpPasswordEncoder) NoOpPasswordEncoder.getInstance();
  }
}
