package com.example.ngac.gui;

import com.example.ngac.method.FlattenedGraph;
import com.example.ngac.method.Policy.Association;

import java.awt.*;
import java.awt.geom.*;
import java.util.Set;

/** The notation of the paper: solid = assignment, dashed = association, thick dotted with an open head = flattened prohibition edge. */
final class Draw {
    static final Font FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);

    /** A rule of G_F as it is drawn: from ua to at (association), or from x to s (flattened prohibition edge). */
    record Rule(String name, int subject, int target, Set<String> ars, boolean prohibition) {
        static Rule of(Association a) { return new Rule(a.name(), a.ua(), a.at(), a.ars(), false); }
        static Rule of(FlattenedGraph.Edge e) { return new Rule(e.name(), e.s(), e.x(), e.ars(), true); }
        int from() { return prohibition ? target : subject; }
        int to() { return prohibition ? subject : target; }
        String label() { return name + " {" + String.join(", ", ars) + "}"; }
    }

    static Graphics2D prepare(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(FONT);
        g2.setColor(Color.BLACK);
        return g2;
    }

    static void assignment(Graphics2D g, Point2D from, Point2D tip) {
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Line2D.Double(from, tip));
        closedHead(g, from, tip);
    }

    /** A rule along the curve from, control, tip (a straight line when control is on it). */
    static void rule(Graphics2D g, Point2D from, Point2D control, Point2D tip, boolean prohibition, boolean selected) {
        float[] dash = prohibition ? new float[]{0.1f, 7f} : new float[]{5f, 4f};
        float width = prohibition ? (selected ? 5f : 3.2f) : (selected ? 3.4f : 1.7f);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, dash, 0f));
        g.draw(new QuadCurve2D.Double(from.getX(), from.getY(), control.getX(), control.getY(), tip.getX(), tip.getY()));
        if (prohibition) openHead(g, control, tip); else closedHead(g, control, tip);
    }

    private static Point2D back(Point2D from, Point2D tip, double length, double degrees) {
        double a = Math.atan2(tip.getY() - from.getY(), tip.getX() - from.getX()) + Math.toRadians(degrees);
        return new Point2D.Double(tip.getX() - length * Math.cos(a), tip.getY() - length * Math.sin(a));
    }
    private static void closedHead(Graphics2D g, Point2D from, Point2D tip) {
        Path2D p = new Path2D.Double();
        Point2D a = back(from, tip, 11, 23), b = back(from, tip, 11, -23);
        p.moveTo(tip.getX(), tip.getY()); p.lineTo(a.getX(), a.getY()); p.lineTo(b.getX(), b.getY()); p.closePath();
        g.fill(p);
    }
    private static void openHead(Graphics2D g, Point2D from, Point2D tip) {
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(tip, back(from, tip, 14, 28)));
        g.draw(new Line2D.Double(tip, back(from, tip, 14, -28)));
    }
    static Point2D middle(Point2D a, Point2D b) { return new Point2D.Double((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2); }
}
