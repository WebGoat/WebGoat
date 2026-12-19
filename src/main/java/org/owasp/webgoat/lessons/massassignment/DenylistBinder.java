/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.InvalidPropertyException;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.WebDataBinder;

/**
 * Deliberately vulnerable: binds every request parameter onto the account, except the ones whose
 * name is on a denylist. The check compares the whole parameter name, so {@code roles} is refused
 * but {@code roles[0]}, {@code membership.tier} and {@code features[vetVideoCalls]} are not: they
 * are different names that still reach the excluded property.
 *
 * <p>This is what {@code binder.setDisallowedFields("admin", "roles", ...)} does with exact
 * names. The lesson keeps its own copy because Spring Framework 7.1 deprecated {@code
 * setDisallowedFields} for removal.
 */
final class DenylistBinder {

  /** Keeps a careless index such as roles[100000] from growing a huge list. */
  static final int MAX_LIST_SIZE = 8;

  record Outcome(List<String> bound, List<String> dropped) {}

  private DenylistBinder() {}

  static Outcome bind(
      PetBuddyAccount account, MultiValueMap<String, String> parameters, Set<String> denylist) {
    var values = new MutablePropertyValues();
    var bound = new ArrayList<String>();
    var dropped = new ArrayList<String>();
    parameters.forEach(
        (name, given) -> {
          if (denylist.contains(name.toLowerCase(Locale.ROOT))) {
            dropped.add(name);
          } else {
            values.add(name, given.size() == 1 ? given.getFirst() : given.toArray(String[]::new));
            bound.add(name);
          }
        });
    var binder = new WebDataBinder(account, "account");
    binder.setAutoGrowCollectionLimit(MAX_LIST_SIZE);
    binder.setIgnoreInvalidFields(true);
    try {
      binder.bind(values);
    } catch (InvalidPropertyException e) {
      // For example an index above MAX_LIST_SIZE: the binder stops, the rest is not bound.
      bound.remove(e.getPropertyName());
      dropped.add(e.getPropertyName() + " (invalid)");
    }
    return new Outcome(bound, dropped);
  }
}
