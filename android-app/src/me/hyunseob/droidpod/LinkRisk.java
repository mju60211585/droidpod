package me.hyunseob.droidpod;

import java.net.URLDecoder;
import java.util.List;
import java.util.regex.Pattern;

/** The Risky Action Guard for notification actions and links. Pure JVM. */
final class LinkRisk {
    private LinkRisk() {
    }

    private static final Pattern MONEY_URL = Pattern.compile("(?i)\\b(transfer|remit|send ?money)\\b");

    /** Judges a notification action by who posted it and what the action is called, not by the chat. */
    static String notification(String pkg, String actionTitle, String... inputLabels) {
        if (RiskGuard.protectedPackage(pkg)) return "protected_package";
        String risk = RiskGuard.classify(actionTitle);
        return risk != null ? risk : RiskGuard.classify(inputLabels);
    }

    /** The package to bind the intent to: the resolved handler, unless it is the chooser. */
    static String bind(String url, String resolved, List<String> handlers) {
        return resolved != null && handlers.contains(resolved) ? resolved : null;
    }

    static String risk(String url, String resolved, List<String> handlers) {
        String bound = bind(url, resolved, handlers);
        if (bound != null) return RiskGuard.protectedPackage(bound) ? "protected_package" : null;
        if (handlers.isEmpty()) return null;
        String decoded = url;
        try {
            decoded = URLDecoder.decode(url, "UTF-8");
        } catch (Exception ignored) {
            // A malformed escape: judge the URL as written.
        }
        String words = decoded.replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ");
        String risk = RiskGuard.classify(decoded, words);
        if (risk != null) return risk;
        return MONEY_URL.matcher(words).find() ? RiskGuard.TRANSFER : null;
    }
}
