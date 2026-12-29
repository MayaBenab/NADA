package com.example.ngac.experiments;

import com.example.ngac.method.Policy;
import java.util.*;

/** Small random policies, used for RQ1 and RQ2. */
final class RandomPolicies {
    static Policy make(Random r) {
        Policy p = new Policy();
        int pcs = 1 + r.nextInt(3), uas = 3 + r.nextInt(6), oas = 3 + r.nextInt(6), us = 2 + r.nextInt(4), os = 3 + r.nextInt(6);
        for (int i = 0; i < pcs; i++) p.node("pc" + i, "PC");
        for (String t : List.of("UA", "OA")) for (int i = 0; i < (t.equals("UA") ? uas : oas); i++) {
            p.node(t + i, t);
            Set<String> up = new TreeSet<>();
            for (int k = 0; k < 1 + r.nextInt(2); k++) up.add(i == 0 || r.nextInt(3) == 0 ? "pc" + r.nextInt(pcs) : t + r.nextInt(i));
            for (String y : up) p.assign(t + i, y);
        }
        for (int i = 0; i < us + os; i++) {
            String n = i < us ? "u" + i : "o" + (i - us), t = i < us ? "UA" : "OA";
            p.node(n, i < us ? "U" : "O");
            Set<String> up = new TreeSet<>();
            for (int k = 0; k < 1 + r.nextInt(2); k++) up.add(t + r.nextInt(i < us ? uas : oas));
            for (String y : up) p.assign(n, y);
        }
        String[] R = {"read", "write", "delete"};
        int as = 4 + r.nextInt(8), ps = 2 + r.nextInt(6);
        for (int i = 0; i < as; i++) p.associate("a" + i, "UA" + r.nextInt(uas), rs(r, R), r.nextInt(6) == 0 ? "o" + r.nextInt(os) : "OA" + r.nextInt(oas));
        for (int i = 0; i < ps; i++) {
            Set<String> inc = new TreeSet<>(), exc = new TreeSet<>();
            int ni = r.nextInt(3), ne = r.nextInt(3); if (ni + ne == 0) ni = 1;
            for (int k = 0; k < ni; k++) inc.add("OA" + r.nextInt(oas));
            for (int k = 0; k < ne; k++) exc.add("OA" + r.nextInt(oas));
            p.prohibit("p" + i, r.nextInt(3) == 0 ? "u" + r.nextInt(us) : "UA" + r.nextInt(uas), rs(r, R), inc, exc, r.nextBoolean());
        }
        return p;
    }
    static Set<String> rs(Random r, String[] R) {
        Set<String> s = new TreeSet<>(); s.add(R[r.nextInt(3)]); if (r.nextBoolean()) s.add(R[r.nextInt(3)]); return s;
    }
}
