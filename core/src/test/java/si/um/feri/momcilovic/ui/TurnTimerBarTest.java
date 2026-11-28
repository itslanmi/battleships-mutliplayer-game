package si.um.feri.momcilovic.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.Color;

import org.junit.jupiter.api.Test;

class TurnTimerBarTest {

    private static final float EPSILON = 0.001f;

    private static void assertColor(Color expected, Color actual) {
        assertEquals(expected.r, actual.r, EPSILON);
        assertEquals(expected.g, actual.g, EPSILON);
        assertEquals(expected.b, actual.b, EPSILON);
    }

    @Test
    void fullClockIsGreenHalfIsGoldEmptyIsRed() {
        assertColor(Palette.GOOD, TurnTimerBar.colorFor(1f, new Color()));
        assertColor(Palette.ACCENT, TurnTimerBar.colorFor(0.5f, new Color()));
        assertColor(Palette.DANGER, TurnTimerBar.colorFor(0f, new Color()));
    }

    @Test
    void colorChangesGraduallyTowardsRed() {
        Color quarter = TurnTimerBar.colorFor(0.25f, new Color());
        // between gold and red: green channel between the two
        assertTrue(quarter.g < Palette.ACCENT.g && quarter.g > Palette.DANGER.g);
    }

    @Test
    void outOfRangeFractionsAreClamped() {
        assertColor(Palette.GOOD, TurnTimerBar.colorFor(3f, new Color()));
        assertColor(Palette.DANGER, TurnTimerBar.colorFor(-1f, new Color()));
    }

    @Test
    void doesNotChangeThePaletteConstants() {
        Color before = new Color(Palette.ACCENT);
        TurnTimerBar.colorFor(0.7f, new Color());
        assertColor(before, Palette.ACCENT);
    }
}
