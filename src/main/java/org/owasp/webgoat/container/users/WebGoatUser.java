/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import java.util.Collection;
import java.util.Collections;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
@Entity
public class WebGoatUser implements UserDetails {

  public static final String ROLE_USER = "WEBGOAT_USER";
  public static final String ROLE_ADMIN = "WEBGOAT_ADMIN";

  @Id private String username;
  private String password;
  private String role = ROLE_USER;

  /** Id of the track the user follows, or {@code null} for the full menu. */
  @Setter private String track;

  /** Whether the user picked a track, or every lesson; until then the start page asks. */
  @Setter private boolean trackChosen;

  @Transient private User user;

  protected WebGoatUser() {}

  public WebGoatUser(String username, String password) {
    this(username, password, ROLE_USER);
  }

  public WebGoatUser(String username, String password, String role) {
    this.username = username;
    this.password = password;
    this.role = role;
    createUser();
  }

  public void createUser() {
    this.user = new User(username, password, getAuthorities());
  }

  public Collection<? extends GrantedAuthority> getAuthorities() {
    return Collections.singleton(new SimpleGrantedAuthority(getRole()));
  }

  public String getRole() {
    return this.role;
  }

  public String getUsername() {
    return this.username;
  }

  public String getPassword() {
    return this.password;
  }

  @Override
  public boolean isAccountNonExpired() {
    return this.user.isAccountNonExpired();
  }

  @Override
  public boolean isAccountNonLocked() {
    return this.user.isAccountNonLocked();
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return this.user.isCredentialsNonExpired();
  }

  @Override
  public boolean isEnabled() {
    return this.user.isEnabled();
  }

  public boolean equals(Object obj) {
    return obj instanceof WebGoatUser webGoatUser && this.user.equals(webGoatUser.user);
  }

  public int hashCode() {
    return user.hashCode();
  }
}
