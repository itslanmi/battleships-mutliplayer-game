package si.um.feri.momcilovic.model;

/**
 * The move clock, using the classic "salvo on a hit" rules:
 * <ul>
 *     <li>the clock only runs while the player is aiming;</li>
 *     <li>it pauses while a shot is in the air;</li>
 *     <li>a hit refills it and the same player fires again;</li>
 *     <li>a miss or running out of time ends the turn, and the clock stays paused until the next
 *     player is ready.</li>
 * </ul>
 * Pure logic, so it can be unit tested and shared by the hot-seat and the LAN game.
 */
public class TurnClock {

    public static final float WARNING_SECONDS = 5f;

    public enum Phase {
        /** Clock running, the player may fire. */
        AIMING,
        /** A shot is in the air; the clock is paused. */
        RESOLVING,
        /** The turn is over; paused until {@link #startTurn()}. */
        TURN_OVER,
        /** The game ended; the clock never runs again. */
        GAME_OVER
    }

    private final float duration;
    private float remaining;
    private Phase phase = Phase.TURN_OVER;
    private boolean timedOut;

    /** @param duration seconds per move, must be positive */
    public TurnClock(float duration) {
        if (!(duration > 0)) {
            throw new IllegalArgumentException("duration must be positive: " + duration);
        }
        this.duration = duration;
        this.remaining = duration;
    }

    /** A new turn begins with a full clock. */
    public void startTurn() {
        if (phase == Phase.GAME_OVER) {
            return;
        }
        remaining = duration;
        timedOut = false;
        phase = Phase.AIMING;
    }

    /**
     * Advances the clock. Only counts down while aiming.
     * @return true exactly once, on the frame the time runs out (the turn is then over)
     */
    public boolean tick(float delta) {
        if (phase != Phase.AIMING || delta <= 0) {
            return false;
        }
        remaining -= delta;
        if (remaining <= 0) {
            remaining = 0;
            timedOut = true;
            phase = Phase.TURN_OVER;
            return true;
        }
        return false;
    }

    /** The player fired: pause until the result is known. @return false if firing isn't allowed now */
    public boolean fire() {
        if (phase != Phase.AIMING) {
            return false;
        }
        phase = Phase.RESOLVING;
        return true;
    }

    /** The shot hit: the clock refills and the same player fires again. */
    public void hit() {
        if (phase == Phase.RESOLVING) {
            remaining = duration;
            phase = Phase.AIMING;
        }
    }

    /** The shot didn't count (e.g. an invalid network reply): keep aiming with the time that was left. */
    public void resume() {
        if (phase == Phase.RESOLVING) {
            phase = Phase.AIMING;
        }
    }

    /** The shot missed: the turn is over. */
    public void miss() {
        if (phase == Phase.RESOLVING) {
            phase = Phase.TURN_OVER;
        }
    }

    /** Someone won; the clock stops for good. */
    public void gameOver() {
        phase = Phase.GAME_OVER;
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean canFire() {
        return phase == Phase.AIMING;
    }

    public boolean isTimedOut() {
        return timedOut;
    }

    public float getRemaining() {
        return remaining;
    }

    public float getDuration() {
        return duration;
    }

    /** Seconds spent aiming the current shot. */
    public float getElapsed() {
        return duration - remaining;
    }

    /** Remaining time from 1 (full) to 0 (empty). */
    public float getFraction() {
        return remaining / duration;
    }

    /** Whole seconds to show, rounded up so "0s" only appears when the time is really up. */
    public int getDisplaySeconds() {
        return (int) Math.ceil(remaining);
    }

    /** The last seconds of an aiming player's clock. */
    public boolean isWarning() {
        return phase == Phase.AIMING && remaining <= WARNING_SECONDS;
    }
}
