package me.hyunseob.droidpod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class TouchRiskTest {
    private static final long SCREEN = 1000L * 2000L;

    private static final class N implements TouchRisk.Node {
        final int l, t, r, b;
        final String label;
        String id;
        boolean click;
        int axis;
        final List<TouchRisk.Node> kids = new ArrayList<>();

        N(int l, int t, int r, int b, String label, N... children) {
            this.l = l;
            this.t = t;
            this.r = r;
            this.b = b;
            this.label = label;
            kids.addAll(Arrays.asList(children));
        }

        N click() {
            click = true;
            return this;
        }

        public boolean contains(int x, int y) {
            return x >= l && x < r && y >= t && y < b;
        }

        public long area() {
            return (long) (r - l) * (b - t);
        }

        public boolean actionable() {
            return click;
        }

        public int scrollAxis() {
            return axis;
        }

        public String resId() {
            return id;
        }

        public String[] labels() {
            return new String[] {label};
        }

        public List<TouchRisk.Node> children() {
            return kids;
        }
    }

    private static N root(N... kids) {
        return new N(0, 0, 1000, 2000, "", kids);
    }

    static void run() {
        // An unlabeled icon inside a control named by its text child.
        N icon = new N(10, 10, 60, 60, "");
        N parent = new N(0, 0, 400, 100, "", icon, new N(100, 10, 300, 90, "송금")).click();
        Check.eq("transfer", TouchRisk.at(root(parent), 30, 30, SCREEN), "icon inside a transfer control");
        // The parent names itself.
        N named = new N(0, 0, 400, 100, "Send money", new N(10, 10, 60, 60, "")).click();
        Check.eq("transfer", TouchRisk.at(root(named), 30, 30, SCREEN), "parent label");
        // A label drawn over an unlabeled clickable view.
        Check.eq("transfer", TouchRisk.at(root(new N(0, 0, 400, 100, "").click(), new N(10, 10, 300, 90, "이체")),
                30, 30, SCREEN), "sibling label over a button");
        N byId = new N(0, 0, 400, 100, "").click();
        byId.id = "com.x:id/btn_remit";
        Check.eq("transfer", TouchRisk.at(root(byId), 30, 30, SCREEN), "resource id");

        N chat = new N(800, 1800, 1000, 1900, "보내기").click();
        N history = new N(0, 0, 1000, 1700, "", new N(0, 0, 500, 100, "송금했어?"));
        Check.eq(null, TouchRisk.at(root(history, chat), 850, 1850, SCREEN), "chat send passes");
        // A page-sized clickable view is not judged by everything on the page.
        N web = new N(0, 0, 1000, 1900, "", new N(0, 1000, 500, 1100, "송금")).click();
        Check.eq(null, TouchRisk.at(root(web), 30, 30, SCREEN), "big clickable container");
        Check.eq("transfer", TouchRisk.at(root(web), 30, 1050, SCREEN), "text in a web view at the point");
        Check.eq(null, TouchRisk.at(null, 30, 30, SCREEN), "no tree");

        // Scrolling a list by a transfer row is not a press of it; dragging it sideways is judged.
        N row = new N(0, 1000, 1000, 1200, "송금 내역").click();
        N list = root(row);
        list.axis = TouchRisk.VERTICAL;
        Check.eq(null, TouchRisk.swipe(list, list, 500, 1100, 500, 300, SCREEN), "vertical scroll");
        Check.eq("transfer", TouchRisk.swipe(list, list, 100, 1100, 900, 1100, SCREEN), "slide across");
        Check.eq("transfer", TouchRisk.swipe(list, list, 500, 1100, 500, 1090, SCREEN), "a short swipe is a press");
        N plain = root(new N(0, 1000, 1000, 1200, "송금"));
        Check.eq("transfer", TouchRisk.swipe(plain, plain, 500, 1100, 500, 300, SCREEN), "start point");
        Check.eq("transfer", TouchRisk.swipe(plain, plain, 500, 300, 500, 1100, SCREEN), "end point");
        Check.eq(null, TouchRisk.swipe(plain, plain, 500, 300, 500, 600, SCREEN), "harmless swipe");

        // Action level: a refused gesture is never sent.
        final int[] sent = {0};
        Check.eq(null, TouchRisk.unlessRisky("transfer", () -> ++sent[0]), "refused");
        Check.eq(0, sent[0], "nothing dispatched");
        Check.eq(1, TouchRisk.unlessRisky(null, () -> ++sent[0]), "allowed");
    }
}
