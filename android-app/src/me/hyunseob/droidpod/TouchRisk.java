package me.hyunseob.droidpod;

import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Supplier;

/**
 * The Risky Action Guard for physical gestures: judges what is under the finger
 * right before a gesture is dispatched. Pure JVM: no android.* imports.
 */
final class TouchRisk {
    private TouchRisk() {
    }

    static final int VERTICAL = 1;
    static final int HORIZONTAL = 2;

    private static final int MAX_VISIT = 4000;
    /** A swipe shorter than this may still land as a press. */
    private static final int MIN_SCROLL_PX = 64;

    interface Node {
        boolean contains(int x, int y);

        long area();

        boolean actionable();

        /** 0 when the node does not scroll, else VERTICAL or HORIZONTAL. */
        int scrollAxis();

        String resId();

        String[] labels();

        List<Node> children();
    }

    private static String own(Node n) {
        String risk = RiskGuard.classify(n.labels());
        return risk != null ? risk : RiskGuard.classifyResId(n.resId());
    }

    private static String subtree(Node root) {
        ArrayDeque<Node> stack = new ArrayDeque<>();
        stack.push(root);
        for (int visited = 0; !stack.isEmpty() && visited < MAX_VISIT; visited++) {
            Node n = stack.pop();
            String risk = own(n);
            if (risk != null) return risk;
            for (Node c : n.children()) stack.push(c);
        }
        return null;
    }

    /**
     * The category of what a touch at (x, y) would press, or null. Judged: every
     * node at the point, and the whole of the innermost clickable control there.
     * Containers over half the screen count only when clickable, and then by
     * their own labels, so that one word on a page does not block the page.
     */
    static String at(Node root, int x, int y, long screenArea) {
        if (root == null) return null;
        ArrayDeque<Node> stack = new ArrayDeque<>();
        stack.push(root);
        Node control = null;
        for (int visited = 0; !stack.isEmpty() && visited < MAX_VISIT; visited++) {
            Node n = stack.pop();
            if (n.contains(x, y)) {
                boolean compact = n.area() <= screenArea / 2;
                if (compact || n.actionable()) {
                    String risk = own(n);
                    if (risk != null) return risk;
                }
                if (compact && n.actionable() && (control == null || n.area() <= control.area())) control = n;
            }
            for (Node c : n.children()) stack.push(c);
        }
        return control == null ? null : subtree(control);
    }

    private static boolean scrolls(Node root, int x, int y, int axis) {
        if (root == null) return false;
        if (root.contains(x, y) && root.scrollAxis() == axis) return true;
        for (Node c : root.children()) {
            if (scrolls(c, x, y, axis)) return true;
        }
        return false;
    }

    /**
     * A swipe is judged at both ends, except when it scrolls the container it
     * starts in: that cancels the press on whatever row the finger went down on.
     */
    static String swipe(Node from, Node to, int x1, int y1, int x2, int y2, long screenArea) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        if (Math.max(dx, dy) >= MIN_SCROLL_PX && scrolls(from, x1, y1, dy >= dx ? VERTICAL : HORIZONTAL)) {
            return null;
        }
        String risk = at(from, x1, y1, screenArea);
        return risk != null ? risk : at(to, x2, y2, screenArea);
    }

    /** Runs send only when there is no risk; null means nothing was sent. */
    static <R> R unlessRisky(String risk, Supplier<R> send) {
        return risk == null ? send.get() : null;
    }
}
