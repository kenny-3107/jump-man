package jumpman;

import java.util.Arrays;
import java.util.List;
import jumpman.Level.Chip;
import jumpman.Level.Ladder;
import jumpman.Level.Platform;
import jumpman.Level.Spikes;
import jumpman.Level.Sweeper;
import jumpman.Level.Vent;

final class Game {
    static final String TITLE = "SKUPPS JUMP !";
    static final int WIDTH = 320;
    static final int HEIGHT = 224;
    private static final List<Level> LEVELS = List.of(
            Level.SIGNAL_TOWER, Level.RELAY_WORKS, Level.STEAM_SHAFT, Level.STATIC_YARD, Level.ECHO_CORE);

    private static final double RUN_SPEED = 1.95;
    private static final double GROUND_ACCELERATION = 0.78;
    private static final double GROUND_BRAKE = 1.15;
    private static final double AIR_ACCELERATION = 0.68;
    private static final double RISE_GRAVITY = 0.26;
    private static final double FALL_GRAVITY = 0.32;
    private static final double JUMP_SPEED = 3.90;
    private static final double CLIMB_SPEED = 1.45;
    private static final int LADDER_REACH = 8;
    private static final int JUMP_BUFFER_TICKS = 6;
    private static final int COYOTE_TICKS = 4;
    private static final int HALF_WIDTH = 4;
    private static final int PLAYER_HEIGHT = 12;
    private static final int INTRO_PANEL_TICKS = 250;
    private static final int PLATFORM_REBUILD_TICKS = 145;

    enum Screen { TITLE, INTRO, PLAYING, PAUSED, LEVEL_CLEAR, CLEARED, GAME_OVER }
    enum IntroScene { TUNING, PORTAL, ON_AIR }

    record Input(int horizontal, int vertical, boolean jump) {}

    private int levelIndex;
    private boolean[] collected;
    private int[] dropStartedAt;
    Screen screen = Screen.TITLE;
    IntroScene introScene = IntroScene.TUNING;
    int sceneTick;
    double x;
    double feet;
    double previousX;
    double previousFeet;
    double animationDistance;
    int facing;
    int tick;
    int lives = 3;
    int chipCount;
    int score;
    int invincible;
    int landingTicks;
    boolean walking;
    boolean grounded;
    Ladder ladder;
    private int jumpBuffer;
    private int coyoteTime;
    private double runSpeed;
    private double fallSpeed;

    Game() {
        resetLevel();
    }

    Level level() {
        return LEVELS.get(levelIndex);
    }

    int levelNumber() {
        return levelIndex + 1;
    }

    Level nextLevel() {
        return LEVELS.get(levelIndex + 1);
    }

    void beginIntro() {
        introScene = IntroScene.TUNING;
        sceneTick = 0;
        screen = Screen.INTRO;
    }

    void advanceIntro() {
        sceneTick = 0;
        switch (introScene) {
            case TUNING -> introScene = IntroScene.PORTAL;
            case PORTAL -> introScene = IntroScene.ON_AIR;
            case ON_AIR -> start();
        }
    }

    void start() {
        levelIndex = 0;
        score = 0;
        lives = 3;
        resetLevel();
        screen = Screen.PLAYING;
    }

    void continueToNextLevel() {
        if (screen == Screen.LEVEL_CLEAR) {
            levelIndex++;
            resetLevel();
            screen = Screen.PLAYING;
        }
    }

    private void resetLevel() {
        collected = new boolean[level().chips().size()];
        dropStartedAt = new int[level().platforms().size()];
        chipCount = 0;
        tick = 0;
        invincible = 0;
        respawn();
    }

    void pause() {
        if (screen == Screen.PLAYING) {
            jumpBuffer = 0;
            previousX = x;
            previousFeet = feet;
            screen = Screen.PAUSED;
        }
    }

    void resume() {
        if (screen == Screen.PAUSED) {
            screen = Screen.PLAYING;
        }
    }

    void step(Input input) {
        if (screen == Screen.TITLE || screen == Screen.INTRO) {
            sceneTick++;
            if (screen == Screen.INTRO && sceneTick >= INTRO_PANEL_TICKS) {
                advanceIntro();
            }
            return;
        }
        if (screen != Screen.PLAYING) {
            return;
        }
        previousX = x;
        previousFeet = feet;
        tick++;
        if (invincible > 0) {
            invincible--;
        }
        if (landingTicks > 0) {
            landingTicks--;
        }
        if (input.jump) {
            jumpBuffer = JUMP_BUFFER_TICKS;
        }

        if (ladder == null && grounded && input.vertical != 0 && jumpBuffer == 0) {
            attachToLadder(input.vertical);
        }
        if (ladder != null) {
            climb(input.vertical);
        } else {
            move(input.horizontal);
        }
        if (jumpBuffer > 0) {
            jumpBuffer--;
        }

        if (feet > HEIGHT) {
            loseLife();
            return;
        }

        Level level = level();
        for (int i = 0; i < level.chips().size(); i++) {
            Chip chip = level.chips().get(i);
            if (!collected[i] && touches(chip.x(), chip.y() - 4, chip.y() + 4, 4)) {
                collected[i] = true;
                chipCount++;
                score += 100;
            }
        }

        if (invincible == 0) {
            for (Sweeper sweeper : level.sweepers()) {
                if (touchesDeckHazard(sweeper.x(tick), sweeper.y(), 8, 6)) {
                    loseLife();
                    return;
                }
            }
            for (Vent vent : level.vents()) {
                if (vent.phase(tick) == Vent.Phase.ACTIVE
                        && touchesDeckHazard(vent.x(), vent.y(), Vent.STEAM_HEIGHT, Vent.HALF_WIDTH)) {
                    loseLife();
                    return;
                }
            }
            for (Spikes spikes : level.spikes()) {
                double halfWidth = (spikes.right() - spikes.left()) / 2.0;
                if (touchesDeckHazard(spikes.left() + halfWidth, spikes.y(), Spikes.HEIGHT, halfWidth)) {
                    loseLife();
                    return;
                }
            }
        }

        if (chipCount == level.chips().size() && grounded && feet == level.exitY() && Math.abs(x - level.exitX()) <= 7) {
            score += 500;
            screen = levelIndex + 1 < LEVELS.size() ? Screen.LEVEL_CLEAR : Screen.CLEARED;
        }
    }

    boolean hasChip(int index) {
        return collected[index];
    }

    boolean isFalling() {
        return fallSpeed > 0;
    }

    int collapseAge(int index) {
        int elapsed = tick - dropStartedAt[index];
        return dropStartedAt[index] == 0 || elapsed >= level().platforms().get(index).dropDelay() + PLATFORM_REBUILD_TICKS
                ? -1 : elapsed;
    }

    private void attachToLadder(int direction) {
        for (Ladder candidate : level().ladders()) {
            int entryY = direction < 0 ? candidate.bottom() : candidate.top();
            if (feet == entryY && Math.abs(x - candidate.x()) <= LADDER_REACH) {
                ladder = candidate;
                x = ladder.x();
                runSpeed = 0;
                coyoteTime = 0;
                landingTicks = 0;
                animationDistance = 0;
                grounded = false;
                return;
            }
        }
    }

    private void climb(int direction) {
        walking = false;
        feet = Math.clamp(feet + direction * CLIMB_SPEED, ladder.top(), ladder.bottom());
        animationDistance += Math.abs(feet - previousFeet);
        if (feet == ladder.top() || feet == ladder.bottom()) {
            grounded = true;
            fallSpeed = 0;
            ladder = null;
        }
    }

    private void move(int horizontal) {
        double target = horizontal * RUN_SPEED;
        double groundAcceleration = horizontal == 0 ? GROUND_BRAKE : GROUND_ACCELERATION;
        double acceleration = grounded ? groundAcceleration : AIR_ACCELERATION;
        runSpeed += Math.clamp(target - runSpeed, -acceleration, acceleration);
        x = Math.clamp(x + runSpeed, 9.0, WIDTH - 9.0);
        double distance = Math.abs(x - previousX);
        walking = distance > 0.01;
        if (walking) {
            facing = runSpeed < 0 ? -1 : 1;
        }

        if (grounded) {
            // Give a jump pressed just after walking off a ledge a few ticks of grace.
            coyoteTime = COYOTE_TICKS;
        }
        if (jumpBuffer > 0 && coyoteTime > 0) {
            fallSpeed = -JUMP_SPEED;
            jumpBuffer = 0;
            coyoteTime = 0;
            landingTicks = 0;
        } else if (!grounded && coyoteTime > 0) {
            coyoteTime--;
        }

        double nextFeet = feet + fallSpeed;
        grounded = false;
        if (fallSpeed >= 0) {
            // Check from top to bottom so a fall lands on the first deck it crosses.
            List<Platform> platforms = level().platforms();
            for (int i = platforms.size() - 1; i >= 0; i--) {
                Platform platform = platforms.get(i);
                if (feet > platform.y() || nextFeet < platform.y() || !platform.supports(x, HALF_WIDTH)) {
                    continue;
                }
                int age = collapseAge(i);
                if (age >= platform.dropDelay()) {
                    continue;
                }
                if (platform.canDrop() && age < 0) {
                    dropStartedAt[i] = tick;
                }
                feet = platform.y();
                if (fallSpeed > 1.0) {
                    landingTicks = 4;
                    animationDistance = 0;
                }
                fallSpeed = 0;
                grounded = true;
                animationDistance += distance;
                return;
            }
        }
        feet = nextFeet;
        fallSpeed += isFalling() ? FALL_GRAVITY : RISE_GRAVITY;
    }

    private boolean touches(double center, int top, int bottom, double halfWidth) {
        return Math.abs(x - center) < HALF_WIDTH + halfWidth && feet > top && feet - PLAYER_HEIGHT < bottom;
    }

    private boolean touchesDeckHazard(double center, int deckY, int height, double halfWidth) {
        return feet <= deckY && touches(center, deckY - height, deckY, halfWidth);
    }

    private void loseLife() {
        lives--;
        if (lives == 0) {
            screen = Screen.GAME_OVER;
        } else {
            respawn();
            invincible = 78;
        }
    }

    private void respawn() {
        Arrays.fill(dropStartedAt, 0);
        x = level().spawnX();
        feet = level().platforms().getFirst().y();
        previousX = x;
        previousFeet = feet;
        facing = 1;
        ladder = null;
        runSpeed = 0;
        fallSpeed = 0;
        jumpBuffer = 0;
        coyoteTime = 0;
        landingTicks = 0;
        animationDistance = 0;
        grounded = true;
        walking = false;
    }
}
