package com.example.ngac.gui;

import com.example.ngac.gui.Draw.Rule;
import com.example.ngac.method.FlattenedGraph;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.BitSet;

/** The structural pattern of one anomaly: subjects on the left, targets on the right, each contained element over its container. */
final class PatternView extends JPanel {
    private static final int LEFT = 110, RIGHT = 400, TOP = 75, MIDDLE = 180, BOTTOM = 285, RADIUS = 40;

    private FlattenedGraph graph;
    private Rule first, second;
    private String title;

    PatternView() { setBackground(Color.WHITE); setPreferredSize(new Dimension(510, 340)); }

    void show(FlattenedGraph graph, String title, Rule first, Rule second) {
        this.graph = graph; this.title = title; this.first = first; this.second = second;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (first == null) return;
        Graphics2D g = Draw.prepare(g0);
        double z = Math.min(getWidth() / 510.0, getHeight() / 340.0);
        g.scale(z, z);
        g.setFont(Draw.FONT.deriveFont(Font.BOLD));
        g.drawString(title, 16, 22);
        g.setFont(Draw.FONT);
        int[] s = heights(first.subject(), second.subject()), t = heights(first.target(), second.target());
        int shift = s[0] == s[1] && t[0] == t[1] ? 18 : 0;     // two rules on the same nodes
        rule(g, first, s[0] - shift, t[0] - shift);
        rule(g, second, s[1] + shift, t[1] + shift);
        side(g, LEFT, s, first.subject(), second.subject(), first.prohibition() ? "s" : "ua", second.prohibition() ? "s" : "ua");
        side(g, RIGHT, t, first.target(), second.target(), first.prohibition() ? "x" : "at", second.prohibition() ? "x" : "at");
    }

    /** Heights of a and b: the contained one on top; both around a common element when neither contains the other. */
    private int[] heights(int a, int b) {
        if (a == b) return new int[]{MIDDLE, MIDDLE};
        return graph.elements(a).get(b) ? new int[]{BOTTOM, TOP} : new int[]{TOP, BOTTOM};
    }
    private void rule(Graphics2D g, Rule r, int ys, int yt) {
        Point2D s = new Point2D.Double(LEFT, ys), t = new Point2D.Double(RIGHT, yt);
        Point2D from = r.prohibition() ? t : s, to = r.prohibition() ? s : t;
        Draw.rule(g, edge(from, to), Draw.middle(from, to), edge(to, from), r.prohibition(), false);
        boolean flat = ys == yt;                                // the label is over the arrow, or beside its left end
        double w = g.getFontMetrics().stringWidth(r.label());
        g.drawString(r.label(), (float) (flat ? (LEFT + RIGHT - w) / 2 : LEFT + 60), flat ? ys - 8 : ys + (yt - ys) * 0.15f + 5);
    }
    private void side(Graphics2D g, int x, int[] y, int a, int b, String roleA, String roleB) {
        if (a == b) { node(g, x, y[0], a, roleA.equals(roleB) ? roleA : roleA + " = " + roleB); return; }
        BitSet common = graph.elements(a);
        if (common.get(b) || graph.elements(b).get(a)) {
            assign(g, x, TOP, BOTTOM);
        } else {
            common.and(graph.elements(b));
            assign(g, x, MIDDLE, TOP);
            assign(g, x, MIDDLE, BOTTOM);
            int e = common.stream().filter(i -> graph.p.is(i, "U") || graph.p.is(i, "O")).findFirst().orElse(common.nextSetBit(0));
            node(g, x, MIDDLE, e, "common");
        }
        node(g, x, y[0], a, roleA);
        node(g, x, y[1], b, roleB);
    }
    private void assign(Graphics2D g, int x, int y1, int y2) {
        Point2D a = new Point2D.Double(x, y1), b = new Point2D.Double(x, y2);
        Draw.assignment(g, edge(a, b), edge(b, a));
    }
    private static Point2D edge(Point2D center, Point2D towards) {
        double k = (RADIUS + 2) / center.distance(towards);
        return new Point2D.Double(center.getX() + (towards.getX() - center.getX()) * k, center.getY() + (towards.getY() - center.getY()) * k);
    }
    private void node(Graphics2D g, int x, int y, int element, String role) {
        Shape circle = new Ellipse2D.Double(x - RADIUS, y - RADIUS, 2 * RADIUS, 2 * RADIUS);
        g.setColor(Color.WHITE);
        g.fill(circle);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(circle);
        String name = graph.p.names.get(element);
        float size = Math.max(7f, Math.min(12f, 12f * 70 / g.getFontMetrics(Draw.FONT.deriveFont(12f)).stringWidth(name)));
        g.setFont(Draw.FONT.deriveFont(size));
        g.drawString(name, x - g.getFontMetrics().stringWidth(name) / 2f, y + 4);
        g.setFont(Draw.FONT.deriveFont(Font.ITALIC));
        g.setColor(Color.GRAY);
        g.drawString(role, x == LEFT ? x - RADIUS - 6 - g.getFontMetrics().stringWidth(role) : x + RADIUS + 6, y + 4);
        g.setColor(Color.BLACK);
        g.setFont(Draw.FONT);
    }
}
