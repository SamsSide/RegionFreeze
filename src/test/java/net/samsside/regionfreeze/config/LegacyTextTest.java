package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyTextTest {

    @Test
    void convertsCodesHexAndSectionSign() {
        assertEquals("<green>ok <bold>x<reset> <#ff8800>y", LegacyText.toMiniMessage("&aok &lx&r &#ff8800y"));
        assertEquals("<red>x", LegacyText.toMiniMessage("§cx"));
    }

    @Test
    void leavesMiniMessageTagsAndTheirContentsAlone() {
        String s = "<click:open_url:https://x.test/?a=1&b=2><gray>go</gray></click>";
        assertEquals(s, LegacyText.toMiniMessage(s));
    }

    @Test
    void leavesUnknownCodesAndTrailingAmpersand() {
        assertEquals("a &z b &", LegacyText.toMiniMessage("a &z b &"));
        assertEquals("&#12345", LegacyText.toMiniMessage("&#12345"));
    }
}
