package me.hyunseob.droidpod;

final class RiskGuardTest {
    private static void cat(String want, String text) {
        Check.eq(want, RiskGuard.classify(text), "classify(" + text + ")");
    }

    static void run() {
        String[] refused = {"송금", "이체하기", "계좌 보내기", "Send money", "송 금", "송\u200b금", "withdr\u0430w",
            "Wire transfer", "출금", "돈 보내기", "Bank Transfer", "withdrawal", "remittance", "send_money"};
        for (String s : refused) cat("transfer", s);

        String[] passing = {"보내기", "Send", "전송", "삭제", "결제", "설치", "Settings", "Password", "비밀번호",
            "Install", "Delete", "Allow", "허용", "Checkout", "통화", "dial", "Search", "7", "1234567 = ",
            "Calculator", "", null};
        for (String s : passing) cat(null, s);
        Check.eq(null, RiskGuard.classify((String[]) null), "classify(null array)");
        Check.eq(null, RiskGuard.classify("Search", null, "OK"), "classify(mixed harmless)");
        Check.eq("transfer", RiskGuard.classify("Search", null, "송금"), "classify(finds in later arg)");

        Check.that(RiskGuard.protectedPackage("com.example.send_money"), "pkg classified transfer");
        Check.that(RiskGuard.protectedPackage("com.bank.wire_transfer"), "pkg wire transfer");
        String[] open = {"android", "com.android.systemui", "com.android.settings", "com.android.vending",
            "com.sec.android.app.samsungapps", "com.google.android.packageinstaller",
            "com.google.android.permissioncontroller", "com.android.calculator2", "com.example.payment", null, ""};
        for (String s : open) Check.that(!RiskGuard.protectedPackage(s), "allowed pkg " + s);

        Check.eq(null, RiskGuard.replyRisk("my otp is 12345"), "reply digits/secret allowed");
        Check.eq(null, RiskGuard.replyRisk("결제 부탁"), "reply payment allowed");
        Check.eq(null, RiskGuard.replyRisk(null), "reply null");
        Check.eq("transfer", RiskGuard.replyRisk("지금 송금해줘"), "reply transfer");
        Check.eq("transfer", RiskGuard.replyRisk("please wire transfer"), "reply wire");

        // Invisible characters that are not category Cf, and fullwidth forms.
        String[] disguised = {"송\u034f금", "송\ufe0f금", "송\u3164금", "이\u115f체", "Send\u180b money",
            "\uff33\uff45\uff4e\uff44 \uff4d\uff4f\uff4e\uff45\uff59", "\u1109\u1169\u11bc\u200b\u1100\u1173\u11b7",
            "Transfer funds", "transfer money", "fund transfer", "Remit"};
        for (String s : disguised) cat("transfer", s);
        for (String s : new String[] {"File transfer", "Permit", "Transfer files"}) cat(null, s);

        String[] ids = {"com.x:id/btn_remit", "com.x:id/remitButton", "com.x:id/btnTransferMoney",
            "com.x:id/bank_account_transfer", "com.x:id/transfer_amount", "com.x:id/songgeum_btn", "money_send"};
        for (String s : ids) Check.eq("transfer", RiskGuard.classifyResId(s), "res id " + s);
        String[] okIds = {"com.x:id/btn_send", "com.x:id/file_transfer", "com.x:id/data_transfer_toggle",
            "com.x:id/permit", "com.x:id/pay_button", "android:id/button1", "", null};
        for (String s : okIds) Check.eq(null, RiskGuard.classifyResId(s), "res id " + s);
    }
}
