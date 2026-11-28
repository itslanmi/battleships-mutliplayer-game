package si.um.feri.momcilovic.model;

/** Cleans player names typed locally or received over the network before they are shown or saved. */
public final class PlayerNames {

    public static final int MAX_LENGTH = 16;

    private PlayerNames() {
    }

    /**
     * Keeps letters, digits, spaces and a few safe symbols (allowlist), collapses whitespace
     * and caps the length. Returns the fallback when nothing usable is left.
     */
    public static String sanitize(String raw, String fallback) {
        if (raw == null) {
            return fallback;
        }
        StringBuilder sb = new StringBuilder();
        boolean lastWasSpace = true; // drops leading spaces
        for (int i = 0; i < raw.length() && sb.length() < MAX_LENGTH; i++) {
            char ch = raw.charAt(i);
            if (Character.isWhitespace(ch)) {
                if (!lastWasSpace) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
            } else if (isAllowed(ch)) {
                sb.append(ch);
                lastWasSpace = false;
            }
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? fallback : result;
    }

    private static boolean isAllowed(char ch) {
        // ASCII only: the bitmap fonts have no glyphs for anything else
        return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')
            || ch == '_' || ch == '-' || ch == '.' || ch == '\'';
    }
}
