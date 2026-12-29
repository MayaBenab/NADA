package com.example.ngac.experiments;

import com.example.ngac.method.*;
import com.example.ngac.method.FlattenedGraph.Edge;
import com.example.ngac.method.Policy.*;
import java.util.*;

/** The definitions of the paper evaluated literally, by enumeration of the sets Elements(x). Shares no code with the detection algorithms. */
public final class Definitions {
    final FlattenedGraph g; final Policy P; final List<Set<Integer>> El = new ArrayList<>();
    Definitions(FlattenedGraph g) {
        this.g = g; P = g.p;
        int n = P.n();
        boolean[][] in = new boolean[n][n];
        for (int i = 0; i < n; i++) in[i][i] = true;
        for (int[] a : P.assign) in[a[0]][a[1]] = true;
        for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) if (in[i][k]) for (int j = 0; j < n; j++) if (in[k][j]) in[i][j] = true;
        for (int x = 0; x < n; x++) { Set<Integer> s = new HashSet<>(); for (int e = 0; e < n; e++) if (in[e][x]) s.add(e); El.add(s); }
    }
    boolean meet(Set<?> a, Set<?> b) { return !Collections.disjoint(a, b); }

    /** Definition "Top Elements", literally. */
    Set<String> flattened() {
        Set<String> out = new TreeSet<>();
        for (Prohibition p : P.prohibitions) {
            Set<Integer> R = new HashSet<>();
            for (int e = 0; e < P.n(); e++) if (!P.is(e, "PC")) {
                boolean some = false, all = true;
                for (int i : p.atis()) { boolean b = El.get(i).contains(e); some |= b; all &= b; }
                for (int i : p.ates()) { boolean b = !El.get(i).contains(e); some |= b; all &= b; }
                if (p.conj() ? all : some) R.add(e);
            }
            for (int x : R) if (R.containsAll(El.get(x))) {
                boolean top = true;
                for (int y = 0; y < P.n(); y++) if (y != x && El.get(y).contains(x) && R.containsAll(El.get(y))) top = false;
                if (top) out.add(p.name() + ":" + x);
            }
        }
        return out;
    }
    Set<String> anomalies() {
        Set<String> out = new TreeSet<>();
        for (Association a : P.associations) {
            List<Association> gen = new ArrayList<>();
            for (Association b : P.associations) if (a != b && meet(a.ars(), b.ars())) {
                if (a.ua() == b.ua() && a.at() == b.at()) out.add((a.ars().equals(b.ars()) ? "full" : "partial") + " " + a.name() + " " + b.name());
                else if (El.get(b.ua()).contains(a.ua()) && El.get(b.at()).contains(a.at())) gen.add(b);
            }
            boolean red = true;
            for (int pc = 0; pc < P.n(); pc++) if (P.is(pc, "PC") && El.get(pc).contains(a.at())) for (String ar : a.ars()) {
                boolean given = false;
                for (Association b : gen) if (El.get(pc).contains(b.at()) && b.ars().contains(ar)) given = true;
                red &= given;
            }
            if (red) for (Association b : gen) out.add("hierarchical " + a.name() + " " + b.name());
        }
        for (Edge r : g.fp) {
            List<Edge> gen = new ArrayList<>();
            for (Edge q : g.fp) if (q != r && meet(r.ars(), q.ars())) {
                if (r.s() == q.s() && r.x() == q.x()) out.add((r.ars().equals(q.ars()) ? "full" : "partial") + " " + r.name() + " " + q.name());
                else if (!r.source().equals(q.source()) && El.get(q.s()).contains(r.s()) && El.get(q.x()).contains(r.x())) gen.add(q);
            }
            boolean red = true;
            for (String ar : r.ars()) { boolean d = false; for (Edge q : gen) d |= q.ars().contains(ar); red &= d; }
            if (red) for (Edge q : gen) out.add("hierarchical " + r.name() + " " + q.name());
            for (Association a : P.associations) if (meet(a.ars(), r.ars())) {
                boolean u = false, e = false;
                for (int x : El.get(a.ua())) if (P.is(x, "U") && El.get(r.s()).contains(x)) u = true;
                for (int x : El.get(a.at())) if (El.get(r.x()).contains(x)) e = true;
                if (u && e) out.add("conflict " + r.name() + " " + a.name());
            }
        }
        return out;
    }
    /** Is the conflict effective: is some user denied a privilege of the policy by it? */
    boolean effective(Edge r, Association a) {
        for (int u : El.get(r.s())) if (P.is(u, "U") && El.get(a.ua()).contains(u)) {
            BitSet S = g.ancestors(List.of(u));
            for (int e : El.get(r.x())) if (El.get(a.at()).contains(e)) {
                Set<String> pr = Decisions.rights(g, S, e, false);
                pr.retainAll(r.ars()); pr.retainAll(a.ars());
                if (!pr.isEmpty()) return true;
            }
        }
        return false;
    }
    static Set<String> keys(List<Pair> ps) { Set<String> r = new TreeSet<>(); for (Pair p : ps) r.add(p.kind() + " " + p.r1() + " " + p.r2()); return r; }
}
