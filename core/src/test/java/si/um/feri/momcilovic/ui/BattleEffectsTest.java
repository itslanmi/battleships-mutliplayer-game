package si.um.feri.momcilovic.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.scenes.scene2d.Actor;

import org.junit.jupiter.api.Test;

class BattleEffectsTest {

    private static final float FRAME = 1f / 60f;
    private static final float EPSILON = 0.0001f;

    private static void runFor(Actor actor, float seconds) {
        for (float t = 0; t < seconds; t += FRAME) {
            actor.act(FRAME);
        }
    }

    @Test
    void shakeMovesTheActorAndPutsItBackExactly() {
        Actor board = new Actor();
        board.setPosition(10f, 20f);

        BattleEffects.shake(board, 8f, 0.4f);
        boolean moved = false;
        for (float t = 0; t < 0.3f; t += FRAME) {
            board.act(FRAME);
            moved |= board.getX() != 10f || board.getY() != 20f;
        }
        runFor(board, 1f);

        assertTrue(moved, "the actor should move while shaking");
        assertEquals(10f, board.getX(), EPSILON);
        assertEquals(20f, board.getY(), EPSILON);
        assertEquals(0, board.getActions().size);
        assertNull(board.getUserObject());
    }

    @Test
    void overlappingShakesStillReturnToTheOriginalRestingPoint() {
        Actor board = new Actor();
        board.setPosition(0f, 0f);

        BattleEffects.shake(board, 10f, 0.5f);
        runFor(board, 0.1f); // mid-shake, the actor is off its resting point
        BattleEffects.shake(board, 10f, 0.5f);
        runFor(board, 1.5f);

        assertEquals(0f, board.getX(), EPSILON);
        assertEquals(0f, board.getY(), EPSILON);
    }

    @Test
    void zeroLengthShakeIsSafe() {
        Actor board = new Actor();
        board.setPosition(5f, 5f);
        BattleEffects.shake(board, 4f, 0f);
        runFor(board, 0.2f);
        assertEquals(5f, board.getX(), EPSILON);
        assertEquals(5f, board.getY(), EPSILON);
    }

    @Test
    void glowIsBrightInTheCenterAndFadesToTheEdge() {
        assertEquals(1f, BattleEffects.glowAlpha(0f), EPSILON);
        assertTrue(BattleEffects.glowAlpha(0.5f) < 1f);
        assertTrue(BattleEffects.glowAlpha(0.5f) > BattleEffects.glowAlpha(0.9f));
        assertEquals(0f, BattleEffects.glowAlpha(1f), EPSILON);
        assertEquals(0f, BattleEffects.glowAlpha(1.5f), EPSILON);
    }

    @Test
    void ringIsEmptyInTheMiddleAndOutside() {
        assertEquals(0f, BattleEffects.ringAlpha(0f), EPSILON);
        assertTrue(BattleEffects.ringAlpha(0.82f) > 0.9f);
        assertEquals(0f, BattleEffects.ringAlpha(1f), EPSILON);
        assertEquals(0f, BattleEffects.ringAlpha(2f), EPSILON);
    }
}
