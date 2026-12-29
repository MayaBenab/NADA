package com.example.ngac.experiments;

import com.example.ngac.method.*;
import java.util.*;

/** Access decisions read on G_F: the privileges, minus the rights denied by the flattened prohibition edges. */
final class Decisions {
    /** Rights that each user holds on each target. Key "user|target", as in PolicyMachine.decisions. */
    static Map<String, Set<String>> onGF(FlattenedGraph g, List<Integer> targets, boolean withProhibitions) {
        Policy P = g.p;
        Map<String, Set<String>> out = new TreeMap<>();
        for (int u : P.all("U")) {
            BitSet S = g.ancestors(List.of(u));
            for (int x : targets) out.put(P.names.get(u) + "|" + P.names.get(x), rights(g, S, x, withProhibitions));
        }
        return out;
    }

    /** S = ancestors of the user. A right must be granted under every policy class that contains x. */
    static Set<String> rights(FlattenedGraph g, BitSet S, int x, boolean withProhibitions) {
        Policy P = g.p;
        BitSet T = g.ancestors(List.of(x));
        Set<String> r = null;
        for (int pc : P.all("PC")) if (T.get(pc)) {
            Set<String> granted = new TreeSet<>();
            for (var a : P.associations)
                if (S.get(a.ua()) && T.get(a.at()) && g.ancestors(List.of(a.at())).get(pc)) granted.addAll(a.ars());
            if (r == null) r = granted; else r.retainAll(granted);
        }
        if (r == null) r = new TreeSet<>();
        if (withProhibitions) for (var e : g.fp) if (S.get(e.s()) && T.get(e.x())) r.removeAll(e.ars());
        return r;
    }

    static int count(Map<String, Set<String>> d) { return d.values().stream().mapToInt(Set::size).sum(); }

    /** Requests "user|target|right" that are decided differently. */
    static List<String> differences(Map<String, Set<String>> x, Map<String, Set<String>> y) {
        List<String> d = new ArrayList<>();
        for (String k : x.keySet()) {
            Set<String> all = new TreeSet<>(x.get(k)); all.addAll(y.get(k));
            for (String r : all) if (x.get(k).contains(r) != y.get(k).contains(r)) d.add(k + "|" + r);
        }
        return d;
    }
}
