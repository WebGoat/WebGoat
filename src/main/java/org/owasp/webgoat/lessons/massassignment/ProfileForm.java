/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import jakarta.validation.constraints.Size;

/**
 * The fix: the request binds to an object that has only the fields a user may change. A nested,
 * indexed or map-keyed parameter has nowhere to go, and a field added to {@link PetBuddyAccount}
 * later does not become bindable by accident.
 */
public record ProfileForm(@Size(max = 60) String displayName, @Size(max = 120) String email) {

  void applyTo(PetBuddyAccount account) {
    if (displayName != null) {
      account.setDisplayName(displayName);
    }
    if (email != null) {
      account.setEmail(email);
    }
  }
}
