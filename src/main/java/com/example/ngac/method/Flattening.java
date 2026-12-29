package com.example.ngac.method;

import com.example.ngac.method.FlattenedGraph.Edge;

import java.util.*;

/**
 * Prohibition flattening: builds G_F from a policy. For each prohibition p, Step 1 computes
 * Range(p), Step 2 its top elements, Step 3 adds one edge (x, ars, s) per top element x.
 */
public final class Flattening {
    private Flattening() {}

    /** Range(p): union (disjunctive) or intersection (conjunctive) of the designated elements. */
    static BitSet range(FlattenedGraph g, Policy.Prohibition p, BitSet notPC) {
        BitSet R = p.conj() ? (BitSet) notPC.clone() : new BitSet(g.n);
        for (int ati : p.atis()) { BitSet e = g.elements(ati); if (p.conj()) R.and(e); else R.or(e); }
        for (int ate : p.ates()) {
            BitSet c = (BitSet) notPC.clone(); c.andNot(g.elements(ate));
            if (p.conj()) R.and(c); else R.or(c);
        }
        return R;
    }

    public static FlattenedGraph flatten(Policy P) {
        FlattenedGraph g = new FlattenedGraph(P);
        BitSet notPC = new BitSet(g.n);
        for (int i = 0; i < g.n; i++) if (!P.is(i, "PC")) notPC.set(i);
        for (Policy.Prohibition p : P.prohibitions) {
            BitSet R = range(g, p, notPC);                                   // Step 1
            BitSet S = new BitSet(g.n);                                      // Step 2: Elements(x) included in Range(p)
            for (int x : g.order) if (R.get(x)) {
                boolean in = true;
                for (int y : g.down[x]) if (!S.get(y)) { in = false; break; }
                if (in) S.set(x);
            }
            int j = 0;
            for (int x = S.nextSetBit(0); x >= 0; x = S.nextSetBit(x + 1)) {
                boolean top = true;
                for (int y : g.up[x]) if (S.get(y)) { top = false; break; }
                if (top) g.fp.add(new Edge(p.name() + "," + (++j), p.name(), x, p.ars(), p.s()));  // Step 3
            }
        }
        return g;
    }
}
