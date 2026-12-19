/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * The account object the profile form binds onto. Only {@code displayName} and {@code email} are
 * meant to be changed by the user; everything else is set by support or billing.
 */
@Data
public class PetBuddyAccount {

  private String displayName = "Sylvester";
  private String email = "sylvester@petbuddy.example";
  private boolean admin;
  private Membership membership = new Membership();
  private List<String> roles = new ArrayList<>(List.of("CUSTOMER"));
  private Map<String, Boolean> features = new LinkedHashMap<>(Map.of("vetVideoCalls", false));

  @Data
  public static class Membership {
    private String tier = "FREE";
    private int discountPercent;
  }

  boolean isPremium() {
    return !"FREE".equalsIgnoreCase(String.valueOf(membership.getTier()))
        || membership.getDiscountPercent() != 0;
  }

  boolean hasAdminRole() {
    return admin || roles.stream().anyMatch("ADMIN"::equalsIgnoreCase);
  }
}
