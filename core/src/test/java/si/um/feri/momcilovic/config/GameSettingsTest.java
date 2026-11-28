package si.um.feri.momcilovic.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GameSettingsTest {

    @Test
    void mapsEveryPresetToItsSeconds() {
        assertEquals(10f, GameSettings.turnDurationSeconds(GameSettings.MOVE_TIME_HARD));
        assertEquals(30f, GameSettings.turnDurationSeconds(GameSettings.MOVE_TIME_MEDIUM));
        assertEquals(60f, GameSettings.turnDurationSeconds(GameSettings.MOVE_TIME_EASY));
    }

    @Test
    void unknownOrMissingValuesFallBackToMedium() {
        assertEquals(30f, GameSettings.turnDurationSeconds(null));
        assertEquals(30f, GameSettings.turnDurationSeconds(""));
        assertEquals(30f, GameSettings.turnDurationSeconds("HARD"));
        assertEquals(30f, GameSettings.turnDurationSeconds("-1"));
    }
}
