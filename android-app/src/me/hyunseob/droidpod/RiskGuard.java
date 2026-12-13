package me.hyunseob.droidpod;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Risky Action Guard (money transfer only), ported from bimo's PhoneRisk (Kotlin). Classifies the
 * text of a control (label, description, resource id, hint, reply text) and
 * names packages where a human must act. Pure JVM: no android.* imports.
 *
 * <p>Always on; there is deliberately no preference and no MCP switch.
 */
final class RiskGuard {
    private RiskGuard() {}

    static final String TRANSFER = "transfer";

    private static final String[] NAMES = {TRANSFER};
    private static final Pattern[] RULES = {
        p("송금|이체|출금|계좌\\s*보내기|돈\\s*보내기|remittance|wire\\s*transfer|bank\\s*transfer|money\\s*transfer|send\\s*money|withdraw(al)?"),
    };
    private static final Pattern FORMAT = Pattern.compile("\\p{Cf}");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String LOOK_FROM = "аеорсхіуѕјοαρνικτ";
    private static final String LOOK_TO = "aeopcxiysjoapvikt";

    private static Pattern p(String re) {
        return Pattern.compile(re);
    }

    private static String normalize(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        t = FORMAT.matcher(t).replaceAll("").replace('_', ' ');
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            int k = LOOK_FROM.indexOf(c);
            b.append(k >= 0 ? LOOK_TO.charAt(k) : c);
        }
        return b.toString();
    }

    /** The first category any of the texts falls in, or null. Rules are checked in order per text. */
    static String classify(String... texts) {
        if (texts == null) return null;
        for (String text : texts) {
            if (text == null || text.isEmpty()) continue;
            String norm = normalize(text);
            String compact = WHITESPACE.matcher(norm).replaceAll("");
            for (int i = 0; i < RULES.length; i++) {
                if (RULES[i].matcher(norm).find() || RULES[i].matcher(compact).find()) return NAMES[i];
            }
        }
        return null;
    }

    /** True when the package name itself classifies as a money transfer. */
    static boolean protectedPackage(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        return TRANSFER.equals(classify(pkg));
    }

    /** Why a notification reply must not be sent by an agent: a money transfer; or null. */
    static String replyRisk(String text) {
        return classify(text);
    }
}
