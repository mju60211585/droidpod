package me.hyunseob.droidpod;

final class InputRiskTest {
    static void run() {
        Check.eq("ab", InputRisk.finalValue("a", "b", true), "append");
        Check.eq("b", InputRisk.finalValue("a", "b", false), "replace");
        Check.eq(null, InputRisk.textRisk("송", null), "half");
        Check.eq(null, InputRisk.textRisk("금", null), "other half");
        Check.eq("transfer", InputRisk.textRisk("금", InputRisk.finalValue("송", "금", true)), "combined value");

        Check.that(InputRisk.imeMatches("a.chat", "a.chat", true), "same field");
        Check.that(!InputRisk.imeMatches("a.chat", "a.chat", false), "focus moved");
        Check.that(!InputRisk.imeMatches("a.other", "a.chat", true), "other package");

        Check.eq(null, InputRisk.submitBlock(true, true, null, "안녕"), "chat submit");
        Check.eq("field_gone", InputRisk.submitBlock(false, true, null, ""), "gone");
        Check.eq("field_changed", InputRisk.submitBlock(true, false, null, ""), "changed");
        Check.eq("transfer", InputRisk.submitBlock(true, true, null, "5만원 송금"), "value changed to transfer");
        Check.eq("transfer", InputRisk.submitBlock(true, true, "transfer", null), "field now transfer");
    }
}
