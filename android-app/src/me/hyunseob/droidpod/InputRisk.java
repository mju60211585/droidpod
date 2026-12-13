package me.hyunseob.droidpod;

/** The Risky Action Guard's decisions about typing and submitting. Pure JVM. */
final class InputRisk {
    private InputRisk() {
    }

    static String finalValue(String before, String text, boolean append) {
        return append && text != null ? before + text : text;
    }

    /** The requested text and the value the field would end up with. */
    static String textRisk(String text, String finalValue) {
        return RiskGuard.classify(text, finalValue);
    }

    /** Whether the input connection still belongs to the field that was checked. */
    static boolean imeMatches(String editorPkg, String fieldPkg, boolean fieldFocused) {
        return fieldFocused && (editorPkg == null || fieldPkg == null || editorPkg.equals(fieldPkg));
    }

    /** Why the IME action must not run now, or null. */
    static String submitBlock(boolean alive, boolean sameField, String fieldRisk, String value) {
        if (!alive) return "field_gone";
        if (!sameField) return "field_changed";
        return fieldRisk != null ? fieldRisk : RiskGuard.classify(value);
    }
}
