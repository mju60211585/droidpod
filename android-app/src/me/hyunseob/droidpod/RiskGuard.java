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
        p("송금|이체|출금|\\btransfer\\s*(money|funds)\\b|\\bfunds?\\s*transfer\\b|\\bremit\\b|계좌\\s*보내기|돈\\s*보내기|remittance|wire\\s*transfer|bank\\s*transfer|money\\s*transfer|send\\s*money|withdraw(al)?"),
    };
    // Signals that are only safe to read in a resource id, after it is split into words.
    private static final Pattern ID_RULE = p("\\b(remit|songgeum|send money|money send|withdraw(al)?)\\b"
            + "|\\btransfer\\b.*\\b(money|bank|account|amount|funds?)\\b"
            + "|\\b(money|bank|account|amount|funds?)\\b.*\\btransfer\\b");
    private static final Pattern CAMEL = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])");
    // Format characters, variation selectors and other invisible fillers.
    private static final Pattern FORMAT = Pattern.compile(
            "[\\p{Cf}\\u034f\\u115f\\u1160\\u17b4\\u17b5\\u180b-\\u180f\\u3164\\ufe00-\\ufe0f\\uffa0]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String LOOK_FROM = "аеорсхіуѕјοαρνικτ";
    private static final String LOOK_TO = "aeopcxiysjoapvikt";

    private static Pattern p(String re) {
        return Pattern.compile(re);
    }

    private static String normalize(String s) {
        // Stripped before NFKC, so that split Hangul jamo compose, and after it (U+3164 and friends).
        String t = Normalizer.normalize(FORMAT.matcher(s).replaceAll(""), Normalizer.Form.NFKC);
        t = FORMAT.matcher(t).replaceAll("").toLowerCase(Locale.ROOT).replace('_', ' ');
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

    /** {@link #classify} for a view's resource id, with the signals an id alone carries. */
    static String classifyResId(String id) {
        if (id == null || id.isEmpty()) return null;
        if (classify(id) != null) return TRANSFER;
        String name = id.substring(id.indexOf('/') + 1);
        String words = normalize(CAMEL.matcher(name).replaceAll(" "));
        return ID_RULE.matcher(words).find() ? TRANSFER : null;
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
