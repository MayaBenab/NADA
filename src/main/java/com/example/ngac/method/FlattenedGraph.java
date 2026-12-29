package com.example.ngac.method;

import java.util.*;

/** G_F = (PE, ASSIGN, ASSOCIATION, FP): the authorization graph with flattened prohibitions. */
public final class FlattenedGraph {
    /** A flattened prohibition edge (x, ars, s); name = p_{i,j} written "pi,j", source = its prohibition. */
    public record Edge(String name, String source, int x, Set<String> ars, int s) {}

    public final Policy p;
    public final int n;
    public final int[][] up;    // up[x]   = { z | (x,z) in ASSIGN }
    public final int[][] down;  // down[x] = { y | (y,x) in ASSIGN }
    public final List<Edge> fp = new ArrayList<>();
    final int[] order;          // every element after the elements assigned to it

    FlattenedGraph(Policy p) {
        this.p = p; n = p.n();
        int[] u = new int[n], d = new int[n];
        for (int[] a : p.assign) { u[a[0]]++; d[a[1]]++; }
        up = new int[n][]; down = new int[n][];
        for (int i = 0; i < n; i++) { up[i] = new int[u[i]]; down[i] = new int[d[i]]; }
        int[] deg = d.clone();
        for (int[] a : p.assign) { up[a[0]][--u[a[0]]] = a[1]; down[a[1]][--d[a[1]]] = a[0]; }
        order = new int[n];
        int h = 0, t = 0;
        for (int i = 0; i < n; i++) if (deg[i] == 0) order[t++] = i;
        while (h < t) for (int z : up[order[h++]]) if (--deg[z] == 0) order[t++] = z;
        if (t != n) throw new IllegalArgumentException("ASSIGN has a cycle");
    }
    public Edge edge(String name) { for (Edge e : fp) if (e.name().equals(name)) return e; throw new NoSuchElementException(name); }
    /** Elements(x): x and every element that it contains. */
    public BitSet elements(int x) { return reach(List.of(x), down); }
    /** Algorithm "Ancestors": the nodes of X and their ancestors. */
    public BitSet ancestors(Iterable<Integer> X) { return reach(X, up); }
    public BitSet ancestors(BitSet X) { return reach(X.stream().boxed()::iterator, up); }

    private BitSet reach(Iterable<Integer> X, int[][] next) {
        BitSet M = new BitSet(n);
        int[] Q = new int[16]; int size = 0;
        for (int x : X) { M.set(x); if (size == Q.length) Q = Arrays.copyOf(Q, 2 * size); Q[size++] = x; }
        while (size > 0) {
            int y = Q[--size];
            for (int z : next[y]) if (!M.get(z)) {
                M.set(z);
                if (size == Q.length) Q = Arrays.copyOf(Q, 2 * size);
                Q[size++] = z;
            }
        }
        return M;
    }
}
