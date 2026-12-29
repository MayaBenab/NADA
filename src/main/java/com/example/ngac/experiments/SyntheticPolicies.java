package com.example.ngac.experiments;

import com.example.ngac.method.Policy;

import java.util.*;

/**
 * Synthetic policies for the scalability experiment (RQ3): a
 * hierarchy of user attributes and one of object attributes (branching factor 3) under three
 * policy classes, 15% of the attributes assigned to a second policy class, one user or object per
 * leaf; 70% associations, 30% prohibitions drawn at random. Among the prohibitions, 70% designate
 * one attribute, 15% the union of two attributes, 15% an attribute except one that it contains.
 */
final class SyntheticPolicies {
    private static final int BRANCHING = 3, PCS = 3, RIGHTS = 8;

    static Policy make(int depth, int rules, long seed) {
        Random r = new Random(seed);
        Policy p = new Policy();
        for (int i = 0; i < PCS; i++) p.node("pc" + i, "PC");
        Map<String, List<String>> children = new HashMap<>();
        List<String> uas = forest(p, "UA", "U", depth, r, children), oas = forest(p, "OA", "O", depth, r, children);
        int associations = rules * 7 / 10;
        Set<String> pairs = new HashSet<>();
        while (p.associations.size() < associations) {
            String ua = pick(uas, r), at = pick(oas, r);
            if (pairs.add(ua + "|" + at)) p.associate("a" + (p.associations.size() + 1), ua, rights(r), at);
        }
        while (p.associations.size() + p.prohibitions.size() < rules) {
            String name = "p" + (p.prohibitions.size() + 1), s = pick(uas, r), at = pick(oas, r);
            int form = r.nextInt(100);
            if (form < 70) p.prohibit(name, s, rights(r), Set.of(at), Set.of(), false);
            else if (form < 85) p.prohibit(name, s, rights(r), new TreeSet<>(List.of(at, pick(oas, r))), Set.of(), false);
            else {
                while (!children.containsKey(at)) at = pick(oas, r);
                p.prohibit(name, s, rights(r), Set.of(at), Set.of(pick(children.get(at), r)), true);
            }
        }
        return p;
    }

    /** Returns the attributes; adds one user or object under each attribute of the last level. */
    private static List<String> forest(Policy p, String type, String leaf, int depth, Random r, Map<String, List<String>> children) {
        List<String> all = new ArrayList<>(), level = new ArrayList<>();
        for (int i = 0; i < PCS; i++) { String n = type + "_" + i; p.node(n, type); p.assign(n, "pc" + i); level.add(n); }
        all.addAll(level);
        for (int d = 1; d < depth; d++) {
            List<String> next = new ArrayList<>();
            for (String parent : level) for (int b = 0; b < BRANCHING; b++) {
                String n = type + "_" + (all.size() + next.size());
                p.node(n, type);
                p.assign(n, parent);
                if (r.nextInt(100) < 15) p.assign(n, "pc" + r.nextInt(PCS));
                children.computeIfAbsent(parent, k -> new ArrayList<>()).add(n);
                next.add(n);
            }
            all.addAll(next);
            level = next;
        }
        for (int i = 0; i < level.size(); i++) { p.node(leaf + "_" + i, leaf); p.assign(leaf + "_" + i, level.get(i)); }
        return all;
    }
    private static String pick(List<String> l, Random r) { return l.get(r.nextInt(l.size())); }
    private static Set<String> rights(Random r) {
        Set<String> s = new TreeSet<>();
        int k = 1 + r.nextInt(3);
        while (s.size() < k) s.add("r" + r.nextInt(RIGHTS));
        return s;
    }
}
