package com.example.ngac.method;

import com.example.ngac.method.FlattenedGraph.Edge;
import com.example.ngac.method.Policy.Association;

import java.util.*;

/** Algorithm "Conflict Detection": Conflicts(r) for each flattened prohibition edge r of G_F. */
public final class ConflictDetection {
    private ConflictDetection() {}

    /** Conflicts(r) for each flattened prohibition edge r, as pairs (r, a). */
    public static List<Pair> detect(FlattenedGraph g) {
        List<Pair> out = new ArrayList<>();
        Policy P = g.p;
        for (Edge r : g.fp) {
            BitSet Users = new BitSet(g.n), es = g.elements(r.s()), ex = g.elements(r.x());
            for (int u = es.nextSetBit(0); u >= 0; u = es.nextSetBit(u + 1)) if (P.is(u, "U")) Users.set(u);
            BitSet S = g.ancestors(Users), T = g.ancestors(ex);
            for (Association a : P.associations)
                if (S.get(a.ua()) && T.get(a.at()) && RedundancyDetection.common(a.ars(), r.ars()))
                    out.add(new Pair("conflict", r.name(), a.name(), pattern(g, a, r)));
        }
        return out;
    }

    /** Pattern number (9 to 19) of a conflict, read on the positions of the subjects and of the targets. */
    public static String pattern(FlattenedGraph g, Association a, Edge r) {
        int i = position(g, a.ua(), r.s()), j = position(g, a.at(), r.x());
        if (i == 3 && j == 3) return "18+19";
        if (j == 3) return "18";
        if (i == 3) return "19";
        return "" + (9 + 3 * i + j);
    }
    /** 0 same, 1 the association's node is contained by the prohibition's, 2 the contrary, 3 none. */
    static int position(FlattenedGraph g, int a, int p) {
        if (a == p) return 0;
        if (g.elements(p).get(a)) return 1;
        if (g.elements(a).get(p)) return 2;
        return 3;
    }
}
