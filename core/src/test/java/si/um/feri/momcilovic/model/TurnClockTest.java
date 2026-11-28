package si.um.feri.momcilovic.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TurnClockTest {

    private static final float EPSILON = 0.0001f;
    private TurnClock clock;

    @BeforeEach
    void setUp() {
        clock = new TurnClock(30f);
    }

    @Test
    void startsPausedUntilTheFirstTurn() {
        assertEquals(TurnClock.Phase.TURN_OVER, clock.getPhase());
        assertFalse(clock.tick(100f));
        assertEquals(30f, clock.getRemaining(), EPSILON);
        assertFalse(clock.canFire());
    }

    @Test
    void countsDownWhileAiming() {
        clock.startTurn();
        clock.tick(10f);

        assertEquals(20f, clock.getRemaining(), EPSILON);
        assertEquals(10f, clock.getElapsed(), EPSILON);
        assertEquals(2f / 3f, clock.getFraction(), EPSILON);
        assertTrue(clock.canFire());
    }

    @Test
    void timeoutFiresExactlyOnceAndEndsTheTurn() {
        clock.startTurn();

        assertFalse(clock.tick(29.9f));
        assertTrue(clock.tick(0.2f));
        assertFalse(clock.tick(1f));

        assertEquals(0f, clock.getRemaining(), EPSILON);
        assertEquals(TurnClock.Phase.TURN_OVER, clock.getPhase());
        assertTrue(clock.isTimedOut());
        assertFalse(clock.fire());
    }

    @Test
    void exactlyReachingZeroIsATimeout() {
        clock.startTurn();
        assertTrue(clock.tick(30f));
    }

    @Test
    void clockIsPausedWhileTheShotIsInTheAir() {
        clock.startTurn();
        clock.tick(5f);
        assertTrue(clock.fire());

        assertFalse(clock.tick(100f));
        assertEquals(25f, clock.getRemaining(), EPSILON);
        assertFalse(clock.canFire());
        assertFalse(clock.fire(), "no second shot while one is in the air");
    }

    @Test
    void hitRefillsTheClockAndKeepsTheTurn() {
        clock.startTurn();
        clock.tick(20f);
        clock.fire();
        clock.hit();

        assertEquals(TurnClock.Phase.AIMING, clock.getPhase());
        assertEquals(30f, clock.getRemaining(), EPSILON);
        assertTrue(clock.canFire());
    }

    @Test
    void missEndsTheTurnAndPausesUntilTheNextPlayerIsReady() {
        clock.startTurn();
        clock.tick(3f);
        clock.fire();
        clock.miss();

        assertEquals(TurnClock.Phase.TURN_OVER, clock.getPhase());
        assertFalse(clock.isTimedOut());
        assertFalse(clock.tick(10f));
        assertEquals(27f, clock.getRemaining(), EPSILON);

        clock.startTurn();
        assertEquals(30f, clock.getRemaining(), EPSILON);
        assertTrue(clock.canFire());
    }

    @Test
    void resumeContinuesWithTheTimeThatWasLeft() {
        clock.startTurn();
        clock.tick(12f);
        clock.fire();
        clock.resume();

        assertEquals(TurnClock.Phase.AIMING, clock.getPhase());
        assertEquals(18f, clock.getRemaining(), EPSILON);
    }

    @Test
    void hitOrMissWithoutAShotInTheAirIsIgnored() {
        clock.startTurn();
        clock.tick(10f);
        clock.hit();
        assertEquals(20f, clock.getRemaining(), EPSILON);
        clock.miss();
        assertEquals(TurnClock.Phase.AIMING, clock.getPhase());
    }

    @Test
    void newTurnClearsTheTimeoutFlag() {
        clock.startTurn();
        clock.tick(31f);
        clock.startTurn();
        assertFalse(clock.isTimedOut());
    }

    @Test
    void gameOverStopsTheClockForGood() {
        clock.startTurn();
        clock.gameOver();
        clock.startTurn();

        assertEquals(TurnClock.Phase.GAME_OVER, clock.getPhase());
        assertFalse(clock.tick(100f));
        assertFalse(clock.fire());
    }

    @Test
    void warningOnlyInTheLastSecondsOfAiming() {
        clock.startTurn();
        clock.tick(24.9f);
        assertFalse(clock.isWarning());
        clock.tick(0.2f);
        assertTrue(clock.isWarning());
        clock.fire();
        assertFalse(clock.isWarning(), "no warning while the shot resolves");
    }

    @Test
    void displayRoundsUp() {
        clock.startTurn();
        clock.tick(0.01f);
        assertEquals(30, clock.getDisplaySeconds());
        clock.tick(29.5f);
        assertEquals(1, clock.getDisplaySeconds());
    }

    @Test
    void negativeOrZeroDeltaDoesNothing() {
        clock.startTurn();
        assertFalse(clock.tick(-5f));
        assertFalse(clock.tick(0f));
        assertEquals(30f, clock.getRemaining(), EPSILON);
    }

    @Test
    void rejectsInvalidDurations() {
        assertThrows(IllegalArgumentException.class, () -> new TurnClock(0f));
        assertThrows(IllegalArgumentException.class, () -> new TurnClock(-1f));
        assertThrows(IllegalArgumentException.class, () -> new TurnClock(Float.NaN));
    }
}
