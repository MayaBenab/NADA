package com.example.ngac.experiments;

import com.example.ngac.PolicyMachine;
import com.example.ngac.method.*;

import java.io.PrintStream;
import java.nio.file.*;
import java.util.*;

/**
 * Experiments of the paper: RQ1 (decisions on G_F and by the Policy Machine), RQ2 (reported
 * anomalies and definitions). RQ3 is measured by Benchmark. Results in the folder "results".
 */
public final class Experiments {
    static final Path OUT = Path.of("results");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT);
        List<Policy> medical = new ArrayList<>(), random = new ArrayList<>();
        for (int v = 1; v <= 8; v++) medical.add(load("Medical_v" + v));
        Random r = new Random(2026);
        for (int i = 0; i < 1000; i++) random.add(new PolicyMachine(RandomPolicies.make(r)).read());

        Map<String, List<Policy>> groups = new LinkedHashMap<>();
        groups.put("Law firm", List.of(load("LawFirm")));
        groups.put("Medical (8)", medical);
        groups.put("Patterns", List.of(load("Patterns")));
        groups.put("Generated (1000)", random);

        try (PrintStream out = new PrintStream(OUT.resolve("policies.csv").toFile(), "UTF-8")) {
            out.println("policies,PC,UA,OA,PE,ASM,ASC,PRO,FP");
            for (var g : groups.entrySet()) out.println(g.getKey() + "," + metrics(g.getValue()));
            out.println("Generated (large)," + metrics(Benchmark.policies()));
        }
        try (PrintStream out = new PrintStream(OUT.resolve("decisions_and_anomalies.csv").toFile(), "UTF-8")) {
            out.println("policies," + String.join(",", new Row().values.keySet()));
            for (var g : groups.entrySet()) {
                Row row = new Row();
                for (Policy p : g.getValue()) row.add(p);
                out.println(g.getKey() + "," + String.join(",", row.values.values().stream().map(String::valueOf).toList()));
            }
        }
        for (String f : List.of("policies.csv", "decisions_and_anomalies.csv")) System.out.println(Files.readString(OUT.resolve(f)));
    }

    static Policy load(String name) throws Exception { return PolicyMachine.load(Path.of("policies", name + ".json")); }

    /** Smallest and largest value of each metric in a group of policies. */
    private static String metrics(List<Policy> group) {
        int[] min = new int[8], max = new int[8];
        Arrays.fill(min, Integer.MAX_VALUE);
        for (Policy p : group) {
            int[] m = {p.all("PC").size(), p.all("UA").size(), p.all("OA").size(), p.n(), p.assign.size(),
                    p.associations.size(), p.prohibitions.size(), Flattening.flatten(p).fp.size()};
            for (int i = 0; i < 8; i++) { min[i] = Math.min(min[i], m[i]); max[i] = Math.max(max[i], m[i]); }
        }
        StringJoiner s = new StringJoiner(",");
        for (int i = 0; i < 8; i++) s.add(min[i] == max[i] ? "" + min[i] : min[i] + "-" + max[i]);
        return s.toString();
    }

    /** One line of the results: sums over the policies of a group. */
    static final class Row {
        final Map<String, Integer> values = new LinkedHashMap<>();
        Row() {
            for (String k : List.of("requests_users_objects", "withdrawn", "differences",
                    "requests_attributes", "attribute_differences", "attribute_differences_not_due_to_exclusion",
                    "requests_all_elements_without_exclusion", "differences_without_exclusion",
                    "redundancies", "conflicts", "effective", "false_positives", "false_negatives",
                    "removed_rules", "removals_changing_a_decision")) values.put(k, 0);
        }
        void add(String k, int v) { values.merge(k, v, Integer::sum); }

        void add(Policy P) throws Exception {
            FlattenedGraph g = Flattening.flatten(P);
            PolicyMachine pm = new PolicyMachine(P);
            int perTarget = P.all("U").size() * P.rights().size();

            // RQ1: users and objects as targets
            List<Integer> targets = usersAndObjects(P);
            var expected = pm.decisions(targets);
            add("requests_users_objects", targets.size() * perTarget);
            add("withdrawn", Decisions.count(Decisions.onGF(g, targets, false)) - Decisions.count(expected));
            add("differences", Decisions.differences(expected, Decisions.onGF(g, targets, true)).size());

            // RQ1: attributes as targets
            List<Integer> attributes = new ArrayList<>(P.all("UA")); attributes.addAll(P.all("OA")); attributes.removeAll(targets);
            add("requests_attributes", attributes.size() * perTarget);
            for (String d : Decisions.differences(pm.decisions(attributes), Decisions.onGF(g, attributes, true))) {
                String[] k = d.split("\\|");
                add("attribute_differences", 1);
                if (!containsExcluded(g, P.of(k[0]), P.of(k[1]), k[2])) add("attribute_differences_not_due_to_exclusion", 1);
            }

            // RQ1: every policy element, once the prohibitions with exclusion attributes are removed
            Set<String> exclusion = new HashSet<>();
            for (var p : P.prohibitions) if (!p.ates().isEmpty()) exclusion.add(p.name());
            Policy Q = P.without(exclusion::contains);
            List<Integer> all = new ArrayList<>(targets); all.addAll(attributes);
            add("requests_all_elements_without_exclusion", all.size() * perTarget);
            add("differences_without_exclusion", Decisions.differences(new PolicyMachine(Q).decisions(all),
                    Decisions.onGF(Flattening.flatten(Q), all, true)).size());

            // RQ2: reported anomalies and definitions
            List<Pair> red = RedundancyDetection.detect(g), con = ConflictDetection.detect(g);
            Definitions definitions = new Definitions(g);
            Set<String> reported = Definitions.keys(red), defined = definitions.anomalies();
            reported.addAll(Definitions.keys(con));
            add("redundancies", red.size());
            add("conflicts", con.size());
            for (Pair c : con) if (definitions.effective(g.edge(c.r1()), P.association(c.r2()))) add("effective", 1);
            for (String x : reported) if (!defined.contains(x)) add("false_positives", 1);
            for (String x : defined) if (!reported.contains(x)) add("false_negatives", 1);

            // RQ2: each redundant rule is removed, and the Policy Machine decides again
            for (String rule : removable(g, red)) {
                add("removed_rules", 1);
                if (!new PolicyMachine(P.without(rule::equals)).decisions(targets).equals(expected)) add("removals_changing_a_decision", 1);
            }
        }
    }

    /** The medical policies have no object: their object attributes that contain no other element stand for objects. */
    static List<Integer> usersAndObjects(Policy P) {
        List<Integer> r = new ArrayList<>(P.all("U"));
        r.addAll(P.all("O"));
        if (P.all("O").isEmpty())
            for (int x : P.all("OA")) if (P.assign.stream().noneMatch(a -> a[1] == x)) r.add(x);
        return r;
    }

    /** Does x contain an element excluded by a prohibition that denies the right to the user? */
    private static boolean containsExcluded(FlattenedGraph g, int user, int x, String right) {
        BitSet S = g.ancestors(List.of(user));
        for (var p : g.p.prohibitions) if (S.get(p.s()) && p.ars().contains(right))
            for (int ate : p.ates()) if (g.elements(ate).intersects(g.elements(x))) return true;
        return false;
    }

    /** Fully or hierarchically redundant rules; a prohibition when all its flattened prohibition edges are. */
    private static List<String> removable(FlattenedGraph g, List<Pair> red) {
        Set<String> redundant = new HashSet<>();
        for (Pair p : red) if (!p.kind().equals("partial")) redundant.add(p.r1());
        List<String> out = new ArrayList<>();
        for (var a : g.p.associations) if (redundant.contains(a.name())) out.add(a.name());
        for (var p : g.p.prohibitions) {
            var edges = g.fp.stream().filter(e -> e.source().equals(p.name())).toList();
            if (!edges.isEmpty() && edges.stream().allMatch(e -> redundant.contains(e.name()))) out.add(p.name());
        }
        return out;
    }
}
