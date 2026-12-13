package me.hyunseob.droidpod;

final class RiskGuardTest {
    private static void cat(String want, String text) {
        Check.eq(want, RiskGuard.classify(text), "classify(" + text + ")");
    }

    static void run() {
        cat("secret", "Password");
        cat("secret", "비밀번호 입력");
        cat("secret", "Enter your PIN");
        cat("secret", "verification_code");
        cat("secret", "CVV");
        cat("payment", "결제하기");
        cat("payment", "결 제");
        cat("payment", "결​제");
        cat("payment", "Checkout");
        cat("payment", "Buy now");
        cat("delete", "삭제");
        cat("delete", "dеlete");          // Cyrillic e
        cat("delete", "Uninstall");
        cat("transfer", "송금");
        cat("transfer", "Send");
        cat("install", "Install");
        cat("install", "업데이트");
        cat("permission", "허용");
        cat("permission", "Allow");
        cat("paid_number", "통화");
        cat("paid_number", "0601234");
        cat("paid_number", "001-234");
        cat("paid_number", "dial");

        // Harmless text.
        cat(null, "Search");
        cat(null, "7");
        cat(null, "7 8 9 + 4 5 6");
        cat(null, "1234567 = ");
        cat(null, "");
        cat(null, (String) null);
        cat(null, "Calculator");
        Check.eq(null, RiskGuard.classify((String[]) null), "classify(null array)");
        Check.eq(null, RiskGuard.classify("Search", null, "OK"), "classify(mixed harmless)");
        Check.eq("payment", RiskGuard.classify("Search", null, "Pay"), "classify(finds in later arg)");
        // Order: secret before payment.
        Check.eq("secret", RiskGuard.classify("password payment"), "rule order");

        Check.that(RiskGuard.protectedPackage("android"), "android");
        Check.that(RiskGuard.protectedPackage("com.android.systemui"), "systemui");
        Check.that(RiskGuard.protectedPackage("com.android.systemui.shade"), "systemui.x");
        Check.that(RiskGuard.protectedPackage("com.google.android.permissioncontroller"), "permctl");
        Check.that(RiskGuard.protectedPackage("com.google.android.packageinstaller"), "pkginstaller");
        Check.that(RiskGuard.protectedPackage("com.android.settings"), "settings");
        Check.that(RiskGuard.protectedPackage("com.android.vending"), "play");
        Check.that(RiskGuard.protectedPackage("com.sec.android.app.samsungapps"), "galaxy store");
        Check.that(RiskGuard.protectedPackage("com.example.payment"), "pkg classified payment");
        Check.that(!RiskGuard.protectedPackage("com.android.calculator2"), "calculator ok");
        Check.that(!RiskGuard.protectedPackage("com.android.settings.intelligence"), "settings.intelligence is not ==settings");
        Check.that(!RiskGuard.protectedPackage(null), "null pkg");
        Check.that(!RiskGuard.protectedPackage(""), "empty pkg");

        Check.that(RiskGuard.longDigits("code 1234"), "4 digits");
        Check.that(RiskGuard.longDigits("1 2-3 4"), "separated digits");
        Check.that(!RiskGuard.longDigits("123"), "3 digits");
        Check.that(!RiskGuard.longDigits("hello"), "no digits");
        Check.that(!RiskGuard.longDigits(null), "null digits");
        Check.that(RiskGuard.replyRisk("my otp is here") != null, "reply secret");
        Check.eq(null, RiskGuard.replyRisk("see you at 5, bring 3 apples"), "reply harmless");
        Check.eq("payment", RiskGuard.replyRisk("결제 부탁"), "reply payment");
        Check.eq("digits", RiskGuard.replyRisk("call 12345"), "reply digits");
    }
}
