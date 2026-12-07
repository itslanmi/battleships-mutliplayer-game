package si.um.feri.momcilovic.ui;

import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.SequenceAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

/**
 * Explosion, splash and screen-shake effects built from scene2d actions, plus the shot sounds.
 * The glow and ring textures are generated once at startup, so no extra image assets are needed.
 */
public class BattleEffects implements Disposable {

    /** Time the shell is "in the air" between the click and the impact. */
    public static final float FLIGHT_TIME = 0.45f;
    /** Delay between the explosions along a sinking ship. */
    public static final float SINK_STEP = 0.18f;

    private static final int TEXTURE_SIZE = 64;
    private static final float RING_THICKNESS = 0.18f;

    private static final float WHISTLE_VOLUME = 0.45f;
    private static final float EXPLOSION_VOLUME = 0.8f;
    private static final float SPLASH_VOLUME = 0.7f;

    private static final Color FLASH = new Color(1f, 0.97f, 0.8f, 1f);
    private static final Color[] FIRE = {
        new Color(1f, 0.85f, 0.2f, 1f), new Color(1f, 0.55f, 0.1f, 1f), new Color(0.95f, 0.25f, 0.05f, 1f)
    };
    private static final Color SMOKE = new Color(0.18f, 0.17f, 0.17f, 0.75f);
    private static final Color FOAM = new Color(0.9f, 0.97f, 1f, 0.95f);
    private static final Color DROPLET = new Color(0.7f, 0.88f, 1f, 1f);

    private final Texture glow;
    private final Texture ring;
    private final Sound whistle;
    private final Sound explosionSound;
    private final Sound splashSound;

    public BattleEffects(Sound whistle, Sound explosionSound, Sound splashSound) {
        this.whistle = whistle;
        this.explosionSound = explosionSound;
        this.splashSound = splashSound;
        glow = createTexture(false);
        ring = createTexture(true);
    }

    // ------------------------------------------------------------------ sound

    /** Starts the falling-shell whistle. @return the id to pass to {@link #impact}. */
    public long launch() {
        return whistle.play(WHISTLE_VOLUME);
    }

    /** Stops the whistle and plays the impact sound. */
    public void impact(long launchId, boolean hit) {
        cancelLaunch(launchId);
        impactSound(hit);
    }

    /** Stops the whistle of a shot that will not land (e.g. an invalid reply). */
    public void cancelLaunch(long launchId) {
        whistle.stop(launchId);
    }

    /** Explosion or splash sound without a whistle (shots coming in from the opponent). */
    public void impactSound(boolean hit) {
        if (hit) {
            explosionSound.play(EXPLOSION_VOLUME);
        } else {
            splashSound.play(SPLASH_VOLUME);
        }
    }

    // ---------------------------------------------------------------- visuals

    /** Fireball with a flash, sparks and rising smoke, centered on (cx, cy). */
    public void explosion(Group layer, float cx, float cy, float scale) {
        Image flash = particle(glow, FLASH, cx, cy, 70 * scale, layer);
        flash.addAction(Actions.sequence(
            Actions.parallel(Actions.scaleTo(2.6f, 2.6f, 0.3f, Interpolation.pow2Out), Actions.fadeOut(0.3f)),
            Actions.removeActor()));

        for (int i = 0; i < 14; i++) {
            Color color = FIRE[i % FIRE.length];
            Image fire = particle(glow, color, cx, cy, MathUtils.random(40f, 64f) * scale, layer);
            float angle = MathUtils.random(360f);
            float distance = MathUtils.random(18f, 46f) * scale;
            float time = MathUtils.random(0.6f, 0.95f);
            fire.addAction(Actions.sequence(
                Actions.parallel(
                    Actions.moveBy(MathUtils.cosDeg(angle) * distance, MathUtils.sinDeg(angle) * distance, time, Interpolation.pow3Out),
                    Actions.scaleTo(2f, 2f, time, Interpolation.pow2Out),
                    Actions.sequence(Actions.delay(time * 0.4f), Actions.fadeOut(time * 0.6f))),
                Actions.removeActor()));
        }

        for (int i = 0; i < 12; i++) {
            Image spark = particle(glow, FIRE[0], cx, cy, 12 * scale, layer);
            float angle = MathUtils.random(360f);
            float distance = MathUtils.random(60f, 110f) * scale;
            float time = MathUtils.random(0.35f, 0.55f);
            spark.addAction(Actions.sequence(
                Actions.parallel(
                    Actions.moveBy(MathUtils.cosDeg(angle) * distance, MathUtils.sinDeg(angle) * distance, time, Interpolation.pow2Out),
                    Actions.fadeOut(time)),
                Actions.removeActor()));
        }

        for (int i = 0; i < 5; i++) {
            Image smoke = particle(glow, SMOKE, cx + MathUtils.random(-14f, 14f), cy, 44 * scale, layer);
            smoke.getColor().a = 0;
            float time = MathUtils.random(1.0f, 1.4f);
            smoke.addAction(Actions.sequence(
                Actions.delay(0.2f + i * 0.05f),
                Actions.parallel(
                    Actions.moveBy(MathUtils.random(-12f, 12f), MathUtils.random(40f, 70f) * scale, time, Interpolation.pow2Out),
                    Actions.scaleTo(2f, 2f, time),
                    Actions.sequence(Actions.alpha(SMOKE.a, 0.15f), Actions.fadeOut(time - 0.15f))),
                Actions.removeActor()));
        }
    }

    /** Water splash: two foam rings and droplets thrown up and falling back. */
    public void splash(Group layer, float cx, float cy) {
        for (int i = 0; i < 2; i++) {
            Image foam = particle(ring, FOAM, cx, cy, 56, layer);
            foam.setScale(0.3f);
            foam.addAction(Actions.sequence(
                Actions.delay(i * 0.15f),
                Actions.parallel(Actions.scaleTo(2.2f, 2.2f, 0.75f, Interpolation.pow2Out), Actions.fadeOut(0.75f)),
                Actions.removeActor()));
        }
        Image column = particle(glow, FOAM, cx, cy, 44, layer);
        column.addAction(Actions.sequence(
            Actions.parallel(Actions.scaleTo(1.2f, 2.4f, 0.25f, Interpolation.pow2Out), Actions.moveBy(0, 14f, 0.25f)),
            Actions.parallel(Actions.scaleTo(0.6f, 0.6f, 0.35f), Actions.fadeOut(0.35f)),
            Actions.removeActor()));
        for (int i = 0; i < 16; i++) {
            Image drop = particle(glow, DROPLET, cx, cy, MathUtils.random(9f, 15f), layer);
            float dx = MathUtils.random(-48f, 48f);
            float up = MathUtils.random(40f, 85f);
            drop.addAction(Actions.sequence(
                Actions.parallel(
                    Actions.moveBy(dx * 0.6f, up, 0.35f, Interpolation.pow2Out),
                    Actions.sequence(Actions.delay(0.35f), Actions.parallel(
                        Actions.moveBy(dx * 0.4f, -up - 10f, 0.4f, Interpolation.pow2In),
                        Actions.fadeOut(0.4f)))),
                Actions.removeActor()));
        }
    }

    /**
     * Shakes an actor around its current position and puts it back exactly where it was.
     * A second shake while one is running restarts from the same resting point (kept in the user object).
     */
    public static void shake(final Actor target, float strength, float duration) {
        float restX = target.getX();
        float restY = target.getY();
        if (target.getUserObject() instanceof float[]) {
            float[] rest = (float[]) target.getUserObject();
            restX = rest[0];
            restY = rest[1];
        }
        target.setUserObject(new float[]{restX, restY});
        target.clearActions();
        int steps = Math.max(2, Math.round(duration / 0.04f));
        float stepTime = duration / steps;
        SequenceAction sequence = Actions.sequence();
        for (int i = 0; i < steps; i++) {
            float falloff = 1f - (float) i / steps;
            sequence.addAction(Actions.moveTo(
                restX + MathUtils.random(-strength, strength) * falloff,
                restY + MathUtils.random(-strength, strength) * falloff,
                stepTime));
        }
        sequence.addAction(Actions.moveTo(restX, restY));
        sequence.addAction(Actions.run(new Runnable() {
            @Override
            public void run() {
                target.setUserObject(null);
            }
        }));
        target.addAction(sequence);
    }

    // ---------------------------------------------------------------- helpers

    private Image particle(Texture texture, Color color, float cx, float cy, float size, Group layer) {
        Image image = new Image(texture);
        image.setSize(size, size);
        image.setOrigin(Align.center);
        image.setPosition(cx, cy, Align.center);
        image.setColor(color);
        image.setTouchable(Touchable.disabled);
        layer.addActor(image);
        return image;
    }

    /** White radial texture: a soft glow, or a ring when {@code ringShape} is true. */
    private static Texture createTexture(boolean ringShape) {
        Pixmap pixmap = new Pixmap(TEXTURE_SIZE, TEXTURE_SIZE, Pixmap.Format.RGBA8888);
        float center = (TEXTURE_SIZE - 1) / 2f;
        for (int y = 0; y < TEXTURE_SIZE; y++) {
            for (int x = 0; x < TEXTURE_SIZE; x++) {
                float d = (float) Math.sqrt((x - center) * (x - center) + (y - center) * (y - center)) / center;
                float alpha = ringShape ? ringAlpha(d) : glowAlpha(d);
                pixmap.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, alpha));
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }

    /** Alpha of the soft glow at a normalized distance from the center (0 = center, 1 = edge). */
    static float glowAlpha(float distance) {
        if (distance >= 1f) {
            return 0f;
        }
        float t = 1f - distance;
        return t * t;
    }

    /** Alpha of the ring at a normalized distance from the center. */
    static float ringAlpha(float distance) {
        float fromEdge = Math.abs(distance - (1f - RING_THICKNESS));
        if (distance >= 1f || fromEdge >= RING_THICKNESS) {
            return 0f;
        }
        return 1f - fromEdge / RING_THICKNESS;
    }

    @Override
    public void dispose() {
        glow.dispose();
        ring.dispose();
    }
}
