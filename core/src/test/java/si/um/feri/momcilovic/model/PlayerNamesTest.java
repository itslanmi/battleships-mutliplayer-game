package si.um.feri.momcilovic.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlayerNamesTest {

    @Test
    void keepsNormalNames() {
        assertEquals("Marko", PlayerNames.sanitize("Marko", "x"));
        assertEquals("Ana-Mia O'Neil", PlayerNames.sanitize("Ana-Mia O'Neil", "x"));
    }

    @Test
    void trimsAndCollapsesWhitespace() {
        assertEquals("Big Boss", PlayerNames.sanitize("   Big \t\t  Boss  ", "x"));
    }

    @Test
    void usesFallbackForNullEmptyOrBlank() {
        assertEquals("Player 1", PlayerNames.sanitize(null, "Player 1"));
        assertEquals("Player 1", PlayerNames.sanitize("", "Player 1"));
        assertEquals("Player 1", PlayerNames.sanitize("    ", "Player 1"));
    }

    @Test
    void capsTheLength() {
        String name = PlayerNames.sanitize("abcdefghijklmnopqrstuvwxyz", "x");
        assertEquals(PlayerNames.MAX_LENGTH, name.length());
        assertEquals("abcdefghijklmnop", name);
    }

    @Test
    void exactlyMaxLengthIsKept() {
        String sixteen = "abcdefghijklmnop";
        assertEquals(sixteen, PlayerNames.sanitize(sixteen, "x"));
    }

    @Test
    void stripsProtocolBreakingCharacters() {
        // newlines would split a LAN message, '|' is the discovery separator
        assertEquals("evil RESULT 0 0", PlayerNames.sanitize("evil\nRESULT 0 0", "x"));
        assertEquals("ab", PlayerNames.sanitize("a|b", "x"));
        assertEquals("ab", PlayerNames.sanitize("a\u0000b", "x"));
    }

    @Test
    void stripsMarkupAndInjectionCharacters() {
        assertEquals("REDhi", PlayerNames.sanitize("[RED]hi", "x"));
        assertEquals("balert1b", PlayerNames.sanitize("<b>alert(1)</b>", "x"));
        assertEquals("x' OR '1''1", PlayerNames.sanitize("x' OR '1'='1", "x"));
        assertEquals("name", PlayerNames.sanitize("{\"name\"}", "x"));
    }

    @Test
    void dropsCharactersTheFontCannotDraw() {
        assertEquals("Momilovi", PlayerNames.sanitize("Momčilović", "x"));
        assertEquals("fallback", PlayerNames.sanitize("☃☃", "fallback"));
    }

    @Test
    void hugeInputIsCappedWithoutScanningEverything() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1_000_000; i++) {
            sb.append('a');
        }
        assertTrue(PlayerNames.sanitize(sb.toString(), "x").length() <= PlayerNames.MAX_LENGTH);
    }
}
