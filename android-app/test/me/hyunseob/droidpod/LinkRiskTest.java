package me.hyunseob.droidpod;

import java.util.Arrays;
import java.util.List;

final class LinkRiskTest {
    static void run() {
        Check.eq(null, LinkRisk.notification("com.kakao.talk", "답장", "메시지 입력"), "chat reply");
        Check.eq("transfer", LinkRisk.notification("com.kakao.talk", "송금하기"), "action title");
        Check.eq("transfer", LinkRisk.notification("com.x", "Reply", "Send money"), "input label");
        Check.eq("protected_package", LinkRisk.notification("com.x.send_money", "Reply"), "source package");

        List<String> two = Arrays.asList("a.one", "a.two");
        Check.eq("a.one", LinkRisk.bind("x://home", "a.one", two), "bound to the handler");
        Check.eq(null, LinkRisk.bind("x://home", "android", two), "chooser, harmless");
        Check.eq(null, LinkRisk.risk("x://home", "android", two), "chooser, harmless allowed");
        for (String url : new String[] {"x://send-money?to=1", "x://transfer", "x://pay?m=%EC%86%A1%EA%B8%88", "x://remit/1"}) {
            Check.eq("transfer", LinkRisk.risk(url, "android", two), "chooser " + url);
            Check.eq(null, LinkRisk.risk(url, "a.one", two), "verified handler " + url);
        }
        Check.eq("protected_package",
                LinkRisk.risk("x://home", "a.send_money", Arrays.asList("a.send_money")), "transfer app");
    }
}
