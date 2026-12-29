package com.example.ngac.experiments;

import com.example.ngac.method.*;

import java.io.PrintStream;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntSupplier;

/**
 * Scalability: time of the flattening, of Redundancy Detection and of Conflict Detection on
 * synthetic policies. Series "rules": 1,215 elements, 500 to 10,000 rules. Series "elements":
 * 2,000 rules, 405 to 32,805 elements. Three policies per size. Each policy is analyzed WARMUP
 * times untimed, then RUNS times timed; the median is kept, then the median of the three policies.
 * Result: results/scalability.csv.
 */
public final class Benchmark {
    private static final int WARMUP = 3, RUNS = 7, SEEDS = 3;

    private static final int[] RULES = {500, 1000, 2000, 4000, 6000, 8000, 10000}, DEPTHS = {4, 5, 6, 7, 8};

    /** The measured policies. */
    static List<Policy> policies() {
        List<Policy> l = new ArrayList<>();
        for (int s = 0; s < SEEDS; s++) {
            for (int rules : RULES) l.add(SyntheticPolicies.make(5, rules, 2026 + s));
            for (int depth : DEPTHS) l.add(SyntheticPolicies.make(depth, 2000, 2026 + s));
        }
        return l;
    }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(Experiments.OUT);
        for (int i = 0; i < 20; i++) measure(SyntheticPolicies.make(5, 1000, i));      // JIT warm-up
        Path file = Experiments.OUT.resolve("scalability.csv");
        try (PrintStream out = new PrintStream(file.toFile(), "UTF-8")) {
            out.println("series,elements,assignments,rules,flattened_edges,flattening_ms,redundancy_ms,conflict_ms,total_ms,"
                    + "redundancy_pairs,conflict_pairs");
            for (int rules : RULES) point(out, "rules", 5, rules);
            for (int depth : DEPTHS) point(out, "elements", depth, 2000);
        }
        System.out.println(Files.readString(file));
        System.out.println(Runtime.version() + ", " + System.getProperty("os.name") + ", processors: " + Runtime.getRuntime().availableProcessors());
    }

    private static void point(PrintStream out, String series, int depth, int rules) {
        double[][] v = new double[9][SEEDS];
        for (int s = 0; s < SEEDS; s++) {
            Policy p = SyntheticPolicies.make(depth, rules, 2026 + s);
            double[] m = measure(p);
            v[0][s] = p.n(); v[1][s] = p.assign.size();
            for (int k = 0; k < 7; k++) v[2 + k][s] = m[k];
        }
        out.printf(Locale.ROOT, "%s,%.0f,%.0f,%d,%.0f,%.3f,%.3f,%.3f,%.3f,%.0f,%.0f%n", series, median(v[0]), median(v[1]), rules,
                median(v[2]), median(v[3]), median(v[4]), median(v[5]), median(v[6]), median(v[7]), median(v[8]));
    }

    /** Edges, three times, total time, redundancy pairs, conflict pairs. */
    private static double[] measure(Policy p) {
        double[][] t = new double[4][RUNS];
        int[] n = new int[3];
        FlattenedGraph[] g = new FlattenedGraph[1];
        for (int r = -WARMUP; r < RUNS; r++) {
            double a = ms(() -> { g[0] = Flattening.flatten(p); return n[0] = g[0].fp.size(); });
            double b = ms(() -> n[1] = RedundancyDetection.detect(g[0]).size());
            double c = ms(() -> n[2] = ConflictDetection.detect(g[0]).size());
            if (r >= 0) { t[0][r] = a; t[1][r] = b; t[2][r] = c; t[3][r] = a + b + c; }
        }
        return new double[]{n[0], median(t[0]), median(t[1]), median(t[2]), median(t[3]), n[1], n[2]};
    }
    private static double ms(IntSupplier s) { long a = System.nanoTime(); s.getAsInt(); return (System.nanoTime() - a) / 1e6; }
    private static double median(double[] v) { double[] s = v.clone(); Arrays.sort(s); return s[s.length / 2]; }
}
