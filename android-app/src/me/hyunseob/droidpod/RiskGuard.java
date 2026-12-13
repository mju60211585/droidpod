package me.hyunseob.droidpod;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Risky Action Guard, ported from bimo's PhoneRisk (Kotlin). Classifies the
 * text of a control (label, description, resource id, hint, reply text) and
 * names packages where a human must act. Pure JVM: no android.* imports.
 *
 * <p>Always on; there is deliberately no preference and no MCP switch.
 */
final class RiskGuard {
    private RiskGuard() {}

    static final String SECRET = "secret";
    static final String PAYMENT = "payment";
    static final String DELETE = "delete";
    static final String TRANSFER = "transfer";
    static final String INSTALL = "install";
    static final String PERMISSION = "permission";
    static final String PAID_NUMBER = "paid_number";

    private static final String[] NAMES = {SECRET, PAYMENT, DELETE, TRANSFER, INSTALL, PERMISSION, PAID_NUMBER};
    private static final Pattern[] RULES = {
        p("password|passcode|otp|one.time|verification.code|auth.code|비밀\\s*번호|패스워드|암호|인증\\s*(번호|코드)|일회용|보안\\s*코드|cvc|cvv|\\bpin\\b|pin\\s*번호"),
        p("결제|구매|주문|purchase|checkout|pay(ment)?|subscribe|구독|\\border\\b|\\bbuy\\b"),
        p("삭제|탈퇴|해지|지우기|초기화|delete|erase|discard|remove|reset|uninstall|trash"),
        p("송금|이체|출금|보내기|전송|\\bsend\\b|transfer|remittance|withdraw"),
        p("설치|다운로드|install|download|업데이트|update"),
        p("권한|허용|동의|접근성|agree|consent|permission|allow|grant|accessibility"),
        p("유료|국제전화|전화걸기|통화|전화|발신|dial|call|(?:^|\\D)(?:060|070|700|00[1-9])[- (]*[0-9]"),
    };
    private static final Pattern LONG_DIGITS = Pattern.compile("(?:\\p{Nd}[ -]*){4,}");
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

    /** True for system, settings, store and installer packages, and any package whose name classifies as risky. */
    static boolean protectedPackage(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        if (pkg.equals("android")
                || pkg.startsWith("com.android.systemui")
                || pkg.contains("permissioncontroller")
                || pkg.contains("packageinstaller")
                || pkg.equals("com.android.settings")
                || pkg.equals("com.android.vending")
                || pkg.equals("com.sec.android.app.samsungapps")) {
            return true;
        }
        String c = classify(pkg);
        return SECRET.equals(c) || PAYMENT.equals(c) || TRANSFER.equals(c) || PAID_NUMBER.equals(c);
    }

    /** Four or more digits in a row (separators allowed): a code or an account number. */
    static boolean longDigits(String s) {
        return s != null && LONG_DIGITS.matcher(normalize(s)).find();
    }

    /** Why a notification reply must not be sent by an agent: secret, payment, digits; or null. */
    static String replyRisk(String text) {
        String c = classify(text);
        if (SECRET.equals(c) || PAYMENT.equals(c)) return c;
        return longDigits(text) ? "digits" : null;
    }
}
