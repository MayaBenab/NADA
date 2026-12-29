package com.example.ngac.gui;

import com.example.ngac.PolicyMachine;
import com.example.ngac.gui.Draw.Rule;
import com.example.ngac.method.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.*;
import java.util.List;

/** The window: policies on the left, graph in the center, anomalies at the bottom. Two steps: flatten, detect. */
public final class MainWindow extends JFrame {
    /** One reported anomaly, as shown in the list. */
    private record Anomaly(String title, Rule first, Rule second) {
        @Override public String toString() { return first.name() + " / " + second.name() + "   (" + title + ")"; }
    }

    private final JList<String> policies = new JList<>();
    private final GraphView graphView = new GraphView();
    private final PatternView patternView = new PatternView();
    private final DefaultListModel<Anomaly> anomalies = new DefaultListModel<>();
    private final JList<Anomaly> anomalyList = new JList<>(anomalies);
    private final JButton flatten = button("1. Flatten prohibitions", this::flatten), detect = button("2. Detect anomalies", this::detect),
            save = button("Save image", this::saveImage);
    private final JLabel status = new JLabel("Select a policy on the left.");

    private Policy policy;
    private FlattenedGraph graph;

    public MainWindow() {
        super("NADA - NGAC Anomaly Detection Analyzer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        for (JButton b : new JButton[]{button("Open policy...", this::open), flatten, detect, save,
                button("Zoom -", () -> graphView.zoom(1 / 1.2)), button("Zoom +", () -> graphView.zoom(1.2)), button("Fit", graphView::fit)}) bar.add(b);

        String[] files = new File("policies").list((d, f) -> f.endsWith(".json"));
        if (files != null) policies.setListData(Arrays.stream(files).sorted().map(f -> f.replace(".json", "")).toArray(String[]::new));
        policies.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        policies.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && policies.getSelectedValue() != null) load(Path.of("policies", policies.getSelectedValue() + ".json"));
        });
        anomalyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        anomalyList.addListSelectionListener(e -> select(anomalyList.getSelectedValue()));

        JSplitPane bottom = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, titled("Anomalies", new JScrollPane(anomalyList)), titled("Pattern", patternView));
        bottom.setDividerLocation(380);
        JSplitPane right = new JSplitPane(JSplitPane.VERTICAL_SPLIT, titled("Graph", new JScrollPane(graphView)), bottom);
        right.setDividerLocation(470);
        right.setResizeWeight(0.7);
        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, titled("Policies", new JScrollPane(policies)), right);
        main.setDividerLocation(170);
        status.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        add(bar, BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setSize(1200, 900);
        setLocationRelativeTo(null);
        enableSteps(false, false);
    }

    private void open() {
        JFileChooser c = new JFileChooser(new File("policies"));
        c.setFileFilter(new FileNameExtensionFilter("Policy (*.json)", "json"));
        if (c.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        policies.clearSelection();
        load(c.getSelectedFile().toPath());
    }
    private void load(Path file) {
        clear();
        try {
            policy = PolicyMachine.load(file);
        } catch (Exception e) {
            enableSteps(false, false);
            JOptionPane.showMessageDialog(this, "This policy cannot be loaded:\n" + e.getMessage(), "NADA", JOptionPane.ERROR_MESSAGE);
            return;
        }
        show(List.of());
        SwingUtilities.invokeLater(graphView::fit);
        enableSteps(true, false);
        status.setText(file.getFileName() + ", loaded in the Policy Machine: " + policy.n() + " policy elements, " + policy.assign.size()
                + " assignments, " + policy.associations.size() + " associations, " + policy.prohibitions.size() + " prohibitions.");
    }
    private void flatten() {
        clear();
        graph = Flattening.flatten(policy);
        show(graph.fp);
        enableSteps(true, true);
        status.setText("Graph G_F: " + policy.prohibitions.size() + " prohibitions flattened into " + graph.fp.size() + " edges (dotted).");
    }
    private void detect() {
        clear();
        List<Pair> redundancies = RedundancyDetection.detect(graph), conflicts = ConflictDetection.detect(graph);
        for (Pair p : redundancies)
            anomalies.addElement(new Anomaly(Character.toUpperCase(p.kind().charAt(0)) + p.kind().substring(1) + " redundancy, pattern " + p.pattern(), rule(p.r1()), rule(p.r2())));
        for (Pair p : conflicts)
            anomalies.addElement(new Anomaly("Conflict, pattern " + p.pattern(), rule(p.r1()), rule(p.r2())));
        if (!anomalies.isEmpty()) anomalyList.setSelectedIndex(0);
        status.setText("Redundancies: " + redundancies.size() + ".   Conflicts: " + conflicts.size() + ".   Select an anomaly to see its two rules.");
    }
    private void select(Anomaly a) {
        if (a == null) { graphView.select(Set.of()); patternView.show(graph, "", null, null); return; }
        graphView.select(Set.of(a.first(), a.second()));
        patternView.show(graph, a.title(), a.first(), a.second());
    }
    private void saveImage() {
        JFileChooser c = new JFileChooser();
        c.setSelectedFile(new File("graph.png"));
        if (c.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            ImageIO.write(graphView.image(), "png", c.getSelectedFile());
            status.setText("Image saved: " + c.getSelectedFile());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "The image cannot be saved:\n" + e.getMessage(), "NADA", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Rule rule(String name) {
        for (var a : policy.associations) if (a.name().equals(name)) return Rule.of(a);
        return Rule.of(graph.edge(name));
    }
    private void show(List<FlattenedGraph.Edge> edges) {
        List<Rule> rules = new ArrayList<>();
        for (var a : policy.associations) rules.add(Rule.of(a));
        for (var e : edges) rules.add(Rule.of(e));
        graphView.show(policy, rules);
    }
    private void clear() { anomalyList.clearSelection(); anomalies.clear(); }
    private void enableSteps(boolean loaded, boolean flattened) {
        flatten.setEnabled(loaded);
        save.setEnabled(loaded);
        detect.setEnabled(flattened);
    }
    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }
    private static JComponent titled(String title, JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(c);
        return p;
    }
}
