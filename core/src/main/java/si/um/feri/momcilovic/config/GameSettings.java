package si.um.feri.momcilovic.config;

/** Preference keys and their parsing, shared by the screens that read settings. */
public final class GameSettings {

    public static final String PREFS_NAME = "settingsPreferences";
    public static final String MOVE_TIME_KEY = "moveTime";

    public static final String MOVE_TIME_HARD = "HARD (10s)";
    public static final String MOVE_TIME_MEDIUM = "MEDIUM (30s)";
    public static final String MOVE_TIME_EASY = "EASY (60s)";
    public static final String DEFAULT_MOVE_TIME = MOVE_TIME_MEDIUM;

    private static final float HARD_SECONDS = 10f;
    private static final float MEDIUM_SECONDS = 30f;
    private static final float EASY_SECONDS = 60f;

    private GameSettings() {
    }

    /** Seconds per move for a stored preference value. Unknown or missing values fall back to MEDIUM. */
    public static float turnDurationSeconds(String moveTimePreference) {
        if (MOVE_TIME_HARD.equals(moveTimePreference)) {
            return HARD_SECONDS;
        }
        if (MOVE_TIME_EASY.equals(moveTimePreference)) {
            return EASY_SECONDS;
        }
        return MEDIUM_SECONDS;
    }
}
