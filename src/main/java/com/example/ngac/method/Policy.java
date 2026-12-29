package com.example.ngac.method;

import java.util.*;
import java.util.function.Predicate;

/** An NGAC policy P = (PE, R): the input of the analysis. Nodes are numbered 0..n-1. */
public final class Policy {
    public record Association(String name, int ua, Set<String> ars, int at) {}
    /** (s, ars, atis, ates); conj = conjunctive prohibition. */
    public record Prohibition(String name, int s, Set<String> ars, Set<Integer> atis, Set<Integer> ates, boolean conj) {}

    public final List<String> names = new ArrayList<>();
    public final List<String> types = new ArrayList<>();
    public final Map<String, Integer> id = new HashMap<>();
    public final List<int[]> assign = new ArrayList<>();
    public final List<Association> associations = new ArrayList<>();
    public final List<Prohibition> prohibitions = new ArrayList<>();

    public int node(String name, String type) {
        if (id.containsKey(name)) throw new IllegalArgumentException("duplicate node " + name);
        id.put(name, names.size()); names.add(name); types.add(type);
        return names.size() - 1;
    }
    public int n() { return names.size(); }
    public boolean is(int x, String t) { return types.get(x).equals(t); }
    public void assign(String x, String y) { assign.add(new int[]{of(x), of(y)}); }
    public int of(String x) {
        Integer i = id.get(x);
        if (i == null) throw new IllegalArgumentException("unknown node " + x);
        return i;
    }
    public void associate(String name, String ua, Set<String> ars, String at) {
        associations.add(new Association(name, of(ua), new TreeSet<>(ars), of(at)));
    }
    public void prohibit(String name, String s, Set<String> ars, Set<String> atis, Set<String> ates, boolean conj) {
        Set<Integer> i = new TreeSet<>(), e = new TreeSet<>();
        for (String a : atis) i.add(of(a));
        for (String a : ates) e.add(of(a));
        prohibitions.add(new Prohibition(name, of(s), new TreeSet<>(ars), i, e, conj));
    }
    public Association association(String name) { for (var a : associations) if (a.name().equals(name)) return a; throw new NoSuchElementException(name); }
    public Set<String> rights() {
        Set<String> r = new TreeSet<>();
        for (var a : associations) r.addAll(a.ars());
        for (var p : prohibitions) r.addAll(p.ars());
        return r;
    }
    public List<Integer> all(String type) {
        List<Integer> r = new ArrayList<>();
        for (int i = 0; i < n(); i++) if (is(i, type)) r.add(i);
        return r;
    }
    /** Copy without some rules (used by the experiments). */
    public Policy without(Predicate<String> rule) {
        Policy q = new Policy();
        for (int i = 0; i < n(); i++) q.node(names.get(i), types.get(i));
        q.assign.addAll(assign);
        for (var a : associations) if (!rule.test(a.name())) q.associations.add(a);
        for (var p : prohibitions) if (!rule.test(p.name())) q.prohibitions.add(p);
        return q;
    }
}
