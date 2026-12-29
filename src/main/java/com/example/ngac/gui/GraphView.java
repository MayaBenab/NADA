package com.example.ngac.gui;

import com.example.ngac.gui.Draw.Rule;
import com.example.ngac.method.Policy;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** The authorization graph: users and user attributes on the left, objects and object attributes on the right, policy classes at the bottom. */
final class GraphView extends JPanel {
    private static final int COLUMN = 150, ROW = 130, MARGIN = 70, GAP = 220, HALF_HEIGHT = 17;

    private Policy policy;
    private List<Rule> rules = List.of();
    private Set<Rule> selected = Set.of();
    private Point2D[] at;                                       // center of each policy element
    private int width = 400, height = 300;
    private double zoom = 1;

    GraphView() { setBackground(Color.WHITE); }

    void show(Policy policy, List<Rule> rules) {
        this.policy = policy;
        this.rules = rules;
        selected = Set.of();
        layoutGraph();
        setZoom(zoom);
    }
    void select(Set<Rule> rules) { selected = rules; repaint(); }

    void zoom(double factor) { setZoom(Math.max(0.2, Math.min(4, zoom * factor))); }
    void fit() { setZoom(Math.min((double) getParent().getWidth() / width, (double) getParent().getHeight() / height)); }
    private void setZoom(double z) {
        zoom = z;
        setPreferredSize(new Dimension((int) (width * z), (int) (height * z)));
        revalidate();
        repaint();
    }

    BufferedImage image() {
        BufferedImage i = new BufferedImage(2 * width, 2 * height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = Draw.prepare(i.getGraphics());
        g.scale(2, 2);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        paintGraph(g);
        return i;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = Draw.prepare(g0);
        g.scale(zoom, zoom);
        if (policy != null) paintGraph(g);
    }

    // ---- positions ----

    private void layoutGraph() {
        int n = policy.n();
        at = new Point2D[n];
        List<List<Integer>> up = new ArrayList<>();             // containers on the same side
        for (int x = 0; x < n; x++) up.add(new ArrayList<>());
        for (int[] a : policy.assign) if (!policy.is(a[1], "PC")) up.get(a[0]).add(a[1]);
        int[] depth = new int[n];
        for (int x = 0; x < n; x++) depth[x] = depth(x, up);

        List<Integer> left = new ArrayList<>(policy.all("U")), right = new ArrayList<>(policy.all("O"));
        left.addAll(policy.all("UA"));
        right.addAll(policy.all("OA"));
        int w1 = side(left, depth, up, MARGIN), w2 = side(right, depth, up, MARGIN + w1 + GAP);
        width = 2 * MARGIN + w1 + GAP + w2;
        int bottom = 0;
        for (Point2D p : at) if (p != null) bottom = Math.max(bottom, (int) p.getY());
        height = bottom + ROW + MARGIN;
        List<Integer> pcs = policy.all("PC");
        for (int i = 0; i < pcs.size(); i++)
            at[pcs.get(i)] = new Point2D.Double(width / 2.0 + (i - (pcs.size() - 1) / 2.0) * COLUMN, bottom + ROW);
    }
    private int depth(int x, List<List<Integer>> up) {
        int d = 0;
        for (int y : up.get(x)) d = Math.max(d, 1 + depth(y, up));
        return d;
    }
    /** Places one side in rows, each element near its containers. Returns the width of the side. */
    private int side(List<Integer> nodes, int[] depth, List<List<Integer>> up, int x0) {
        TreeMap<Integer, List<Integer>> rows = new TreeMap<>();
        for (int x : nodes) rows.computeIfAbsent(depth[x], k -> new ArrayList<>()).add(x);
        int columns = rows.values().stream().mapToInt(List::size).max().orElse(0);
        for (var row : rows.entrySet()) {
            List<Integer> l = row.getValue();
            l.sort(Comparator.comparingDouble((Integer x) -> up.get(x).stream().mapToDouble(y -> at[y].getX()).average().orElse(0))
                    .thenComparing(x -> policy.names.get(x)));
            for (int i = 0; i < l.size(); i++)
                at[l.get(i)] = new Point2D.Double(x0 + (i + 0.5 + (columns - l.size()) / 2.0) * COLUMN, MARGIN + (rows.lastKey() - row.getKey()) * ROW);
        }
        return columns * COLUMN;
    }

    // ---- drawing ----

    private void paintGraph(Graphics2D g) {
        for (int[] a : policy.assign) Draw.assignment(g, at[a[0]], border(g, at[a[0]], a[1]));
        List<Point2D> controls = new ArrayList<>();
        for (Rule r : rules) {
            Point2D from = at[r.from()], to = at[r.to()], c = Draw.middle(from, to);
            if (r.prohibition()) {                              // curved, not to cover the associations
                double dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), d = Math.max(1, Math.hypot(dx, dy)), o = Math.min(d / 4, 90);
                c = new Point2D.Double(c.getX() - dy / d * o, c.getY() + dx / d * o);
            }
            controls.add(c);
            Draw.rule(g, from, c, border(g, c, r.to()), r.prohibition(), selected.contains(r));
        }
        Set<Integer> grey = new HashSet<>();
        for (Rule r : selected) { grey.add(r.subject()); grey.add(r.target()); }
        List<Rectangle2D> used = new ArrayList<>();
        for (int x = 0; x < policy.n(); x++) used.add(node(g, x, grey.contains(x)));
        for (int i = 0; i < rules.size(); i++) label(g, rules.get(i), controls.get(i), used);
    }
    private double halfWidth(Graphics2D g, int x) { return Math.max(40, g.getFontMetrics().stringWidth(policy.names.get(x)) / 2.0 + 11); }

    /** Where the segment from -> x enters the box of x. */
    private Point2D border(Graphics2D g, Point2D from, int x) {
        double dx = from.getX() - at[x].getX(), dy = from.getY() - at[x].getY();
        double t = Math.min(1, Math.min(halfWidth(g, x) / Math.max(1e-9, Math.abs(dx)), HALF_HEIGHT / Math.max(1e-9, Math.abs(dy))));
        return new Point2D.Double(at[x].getX() + dx * t, at[x].getY() + dy * t);
    }
    private Rectangle2D node(Graphics2D g, int x, boolean grey) {
        double w = halfWidth(g, x);
        Rectangle2D box = new Rectangle2D.Double(at[x].getX() - w, at[x].getY() - HALF_HEIGHT, 2 * w, 2 * HALF_HEIGHT);
        boolean pc = policy.is(x, "PC"), right = policy.is(x, "O") || policy.is(x, "OA");
        Shape s = right ? new Ellipse2D.Double(box.getX(), box.getY(), box.getWidth(), box.getHeight()) : box;
        g.setColor(grey ? new Color(0xd9d9d9) : pc ? Color.BLACK : Color.WHITE);
        g.fill(s);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(grey ? 3f : 1.6f));
        g.draw(s);
        g.setColor(pc && !grey ? Color.WHITE : Color.BLACK);
        String name = policy.names.get(x);
        g.drawString(name, (float) (at[x].getX() - g.getFontMetrics().stringWidth(name) / 2.0), (float) at[x].getY() + 5);
        g.setColor(Color.BLACK);
        return box;
    }
    /** Writes the label on the edge, where it covers the least. */
    private void label(Graphics2D g, Rule r, Point2D c, List<Rectangle2D> used) {
        Point2D a = at[r.from()], b = at[r.to()];
        double w = g.getFontMetrics().stringWidth(r.label()) + 6, least = Double.MAX_VALUE;
        Rectangle2D best = null;
        for (double t : new double[]{0.5, 0.42, 0.58, 0.34, 0.66, 0.26, 0.74, 0.2, 0.8}) {
            double u = 1 - t, x = u * u * a.getX() + 2 * u * t * c.getX() + t * t * b.getX(), y = u * u * a.getY() + 2 * u * t * c.getY() + t * t * b.getY();
            Rectangle2D box = new Rectangle2D.Double(x - w / 2, y - 9, w, 18);
            double covered = 0;
            for (Rectangle2D o : used) if (o.intersects(box)) { Rectangle2D i = o.createIntersection(box); covered += i.getWidth() * i.getHeight(); }
            if (covered < least) { least = covered; best = box; }
        }
        used.add(best);
        g.setColor(Color.WHITE);
        g.fill(best);
        g.setColor(Color.BLACK);
        g.drawString(r.label(), (float) best.getX() + 3, (float) best.getY() + 14);
    }
}
