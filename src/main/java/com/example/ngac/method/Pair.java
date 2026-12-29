package com.example.ngac.method;

/**
 * One reported pair of rules: r2 is in Red(r1) (kind full, partial or hierarchical) or in
 * Conflicts(r1) (kind conflict). pattern = number of the structural pattern, 1 to 19.
 */
public record Pair(String kind, String r1, String r2, String pattern) {}
