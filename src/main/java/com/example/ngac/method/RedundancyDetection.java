package com.example.ngac.method;

import com.example.ngac.method.FlattenedGraph.Edge;
import com.example.ngac.method.Policy.Association;

import java.util.*;

/** Algorithm "Redundancy Detection": Red(r) for each rule r of G_F. */
public final class RedundancyDetection {
    private RedundancyDetection() {}

    static boolean common(Set<String> a, Set<String> b) {
        for (String x : a) if (b.contains(x)) return true;
        return false;
    }

    /** Red(r) for each rule r, as pairs (r, r'). */
    public static List<Pair> detect(FlattenedGraph g) {
        List<Pair> out = new ArrayList<>();
        Policy P = g.p;
        List<Integer> PC = P.all("PC");
        Map<Integer, BitSet> inPc = new HashMap<>();
        for (int pc : PC) inPc.put(pc, g.elements(pc));
        for (Association a : P.associations) {
            List<Association> general = new ArrayList<>();
            BitSet S = g.ancestors(List.of(a.ua())), T = g.ancestors(List.of(a.at()));
            for (Association b : P.associations) if (b != a)
                if (S.get(b.ua()) && T.get(b.at()) && common(a.ars(), b.ars())) {
                    if (b.ua() == a.ua() && b.at() == a.at())
                        out.add(new Pair(a.ars().equals(b.ars()) ? "full" : "partial", a.name(), b.name(), "1"));
                    else general.add(b);
                }
            boolean redundant = true;
            for (int pc : PC) if (T.get(pc)) {
                Set<String> rights = new HashSet<>();
                for (Association b : general) if (inPc.get(pc).get(b.at())) rights.addAll(b.ars());
                if (!rights.containsAll(a.ars())) redundant = false;
            }
            if (redundant) for (Association b : general)
                out.add(new Pair("hierarchical", a.name(), b.name(), a.ua() == b.ua() ? "2" : a.at() == b.at() ? "3" : "4"));
        }
        for (Edge r : g.fp) {
            List<Edge> general = new ArrayList<>();
            Set<String> rights = new HashSet<>();
            BitSet T = g.ancestors(List.of(r.x())), S = g.ancestors(List.of(r.s()));
            for (Edge q : g.fp) if (q != r)
                if (T.get(q.x()) && S.get(q.s()) && common(r.ars(), q.ars())) {
                    if (q.x() == r.x() && q.s() == r.s())
                        out.add(new Pair(r.ars().equals(q.ars()) ? "full" : "partial", r.name(), q.name(), "5"));
                    else { general.add(q); rights.addAll(q.ars()); }
                }
            if (rights.containsAll(r.ars())) for (Edge q : general)
                out.add(new Pair("hierarchical", r.name(), q.name(), r.s() == q.s() ? "6" : r.x() == q.x() ? "7" : "8"));
        }
        return out;
    }
}
