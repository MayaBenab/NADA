package com.example.ngac;

import com.example.ngac.method.Policy;
import gov.nist.ngac.pm.core.common.exception.PMException;
import gov.nist.ngac.pm.core.common.prohibition.NodeProhibition;
import gov.nist.ngac.pm.core.impl.memory.pap.MemoryPAP;
import gov.nist.ngac.pm.core.pap.operation.accessright.AccessRightSet;
import gov.nist.ngac.pm.core.pap.query.model.context.*;
import org.json.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * The only link with the NIST Policy Machine (policy-machine-core, not modified): creates a
 * policy in it, reads the policy back, and asks for its access decisions.
 */
public final class PolicyMachine {
    private final Policy file;
    private final MemoryPAP pap = new MemoryPAP();
    private final long[] id;                                   // Policy Machine id of each policy element
    private final Map<Long, String> name = new HashMap<>();

    /** Loads a policy file into the Policy Machine and returns the policy read back from it. */
    public static Policy load(Path json) throws IOException, PMException {
        return new PolicyMachine(parse(new JSONObject(Files.readString(json)))).read();
    }

    /** Creates the policy in the Policy Machine. */
    public PolicyMachine(Policy file) throws PMException {
        this.file = file;
        id = new long[file.n()];
        pap.modify().operations().setResourceAccessRights(new AccessRightSet(file.rights()));
        for (int x = 0; x < file.n(); x++) create(x, new HashSet<>());
        // The Policy Machine keeps ONE association per pair (ua, at), the last one: the rights are gathered.
        Map<List<Integer>, Set<String>> pairs = new LinkedHashMap<>();
        for (var a : file.associations) pairs.computeIfAbsent(List.of(a.ua(), a.at()), k -> new TreeSet<>()).addAll(a.ars());
        for (var e : pairs.entrySet())
            pap.modify().graph().associate(id[e.getKey().get(0)], id[e.getKey().get(1)], new AccessRightSet(e.getValue()));
        for (var p : file.prohibitions)
            pap.modify().prohibitions().createNodeProhibition(p.name(), id[p.s()], new AccessRightSet(p.ars()), ids(p.atis()), ids(p.ates()), p.conj());
    }

    /** Creates x after the elements it is assigned to. */
    private void create(int x, Set<Integer> path) throws PMException {
        if (id[x] != 0) return;
        String n = file.names.get(x);
        if (!path.add(x)) throw new IllegalArgumentException("the assignments of " + n + " form a cycle");
        List<Long> parents = new ArrayList<>();
        for (int[] a : file.assign) if (a[0] == x) { create(a[1], path); parents.add(id[a[1]]); }
        var graph = pap.modify().graph();
        id[x] = switch (file.types.get(x)) {
            case "PC" -> graph.createPolicyClass(n);
            case "UA" -> graph.createUserAttribute(n, parents);
            case "OA" -> graph.createObjectAttribute(n, parents);
            case "U" -> graph.createUser(n, parents);
            case "O" -> graph.createObject(n, parents);
            default -> throw new IllegalArgumentException("unknown type " + file.types.get(x));
        };
        name.put(id[x], n);
    }

    /**
     * Reads the policy through the queries of the Policy Machine. The file only gives what is not
     * stored there: the names and the order of the rules, and the separate associations of a same pair.
     */
    public Policy read() throws PMException {
        var graph = pap.query().graph();
        Policy p = new Policy();
        for (long x : id) p.node(graph.getNodeById(x).getName(), graph.getNodeById(x).getType().name());
        for (long x : id)
            for (long y : new TreeSet<>(graph.getAdjacentDescendants(x))) p.assign(name.get(x), name.get(y));
        for (var a : file.associations) {
            boolean single = file.associations.stream().filter(b -> b.ua() == a.ua() && b.at() == a.at()).count() == 1;
            for (var stored : graph.getAssociationsWithSource(id[a.ua()])) if (stored.target() == id[a.at()])
                p.associate(a.name(), name.get(id[a.ua()]), single ? new TreeSet<>(stored.arset()) : a.ars(), name.get(stored.target()));
        }
        for (var f : file.prohibitions) {
            var q = (NodeProhibition) pap.query().prohibitions().getProhibition(f.name());
            p.prohibit(q.getName(), name.get(q.getNodeId()), new TreeSet<>(q.getAccessRightSet()),
                    names(q.getInclusionSet()), names(q.getExclusionSet()), q.isConjunctive());
        }
        return p;
    }

    /** Access rights that each user holds on each target (query computePrivileges). Key "user|target". */
    public Map<String, Set<String>> decisions(List<Integer> targets) throws PMException {
        List<TargetContext> t = new ArrayList<>();
        for (int x : targets) t.add(NodeTargetContext.of(id[x]));
        Map<String, Set<String>> out = new TreeMap<>();
        for (int u : file.all("U")) {
            var r = pap.query().access().computePrivileges(NodeUserContext.of(id[u]), t);
            for (int k = 0; k < targets.size(); k++)
                out.put(file.names.get(u) + "|" + file.names.get(targets.get(k)), new TreeSet<>(r.get(k)));
        }
        return out;
    }

    private Set<Long> ids(Set<Integer> xs) { Set<Long> r = new HashSet<>(); for (int x : xs) r.add(id[x]); return r; }
    private Set<String> names(Set<Long> xs) { Set<String> r = new TreeSet<>(); for (long x : xs) r.add(name.get(x)); return r; }

    // ---- policy file ----

    private static Policy parse(JSONObject g) {
        Policy p = new Policy();
        for (JSONObject o : objects(g, "nodes")) p.node(o.getString("name"), o.getString("type"));
        for (JSONObject o : objects(g, "assignments")) p.assign(o.getString("source"), o.getString("target"));
        for (JSONObject o : objects(g, "associations"))
            p.associate(o.optString("name", "a" + (p.associations.size() + 1)), o.getString("source"),
                    strings(o.getJSONArray("operations")), o.getString("target"));
        for (JSONObject o : objects(g, "prohibitions")) {
            Set<String> inclusion = new TreeSet<>(), exclusion = new TreeSet<>();
            JSONObject c = o.getJSONObject("containers");
            for (String x : c.keySet()) (c.getBoolean(x) ? exclusion : inclusion).add(x);
            p.prohibit(o.getString("name"), o.getString("subject"), strings(o.getJSONArray("ops")), inclusion, exclusion, o.getBoolean("intersection"));
        }
        return p;
    }
    private static List<JSONObject> objects(JSONObject g, String key) {
        List<JSONObject> r = new ArrayList<>();
        for (Object o : g.getJSONArray(key)) r.add((JSONObject) o);
        return r;
    }
    private static Set<String> strings(JSONArray a) {
        Set<String> r = new TreeSet<>();
        for (Object o : a) r.add((String) o);
        return r;
    }
}
