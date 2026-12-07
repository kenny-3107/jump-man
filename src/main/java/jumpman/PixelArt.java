package jumpman;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;
import jumpman.Level.Chip;
import jumpman.Level.Ladder;
import jumpman.Level.Platform;
import jumpman.Level.Spikes;
import jumpman.Level.Sweeper;
import jumpman.Level.Vent;

final class PixelArt {
    static final Color BLACK = Color.BLACK;
    static final Color WHITE = Color.WHITE;
    static final Color BRIGHT = new Color(200, 200, 200);
    static final Color MID = new Color(115, 115, 115);
    static final Color DIM = new Color(50, 50, 50);
    static final Color SHADOW = new Color(25, 25, 25);
    private static final Map<Level, BufferedImage> STAGES = new IdentityHashMap<>();

    private static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789/-.!?";
    // Each hex pair encodes one row of a five-pixel-wide character.
    private static final int[][] FONT = decodeFont(
        "0E11111F111111", "1E11111E11111E", "0F10101010100F", "1E11111111111E",
        "1F10101E10101F", "1F10101E101010", "0F10101711110F", "1111111F111111",
        "0E04040404040E", "0702020212120C", "11121418141211", "1010101010101F",
        "111B1515111111", "11191513111111", "0E11111111110E", "1E11111E101010",
        "0E11111115120D", "1E11111E141211", "0F10100E01011E", "1F040404040404",
        "1111111111110E", "11111111110A04", "11111115151B11", "11110A040A1111",
        "11110A04040404", "1F01020408101F", "0E11131519110E", "040C040404040E",
        "0E11010204081F", "1E01010601011E", "02060A121F0202", "1F10101E01011E",
        "0610101E11110E", "1F010204080808", "0E11110E11110E", "0E11110F01010C",
        "01010204081010", "0000001F000000", "00000000000C0C", "0E0E0E04040004",
        "0E110102040004"
    );

    private static final String[] HEART = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."};

    private PixelArt() {}

    static void draw(Graphics2D g, Game game, double progress) {
        if (game.screen == Game.Screen.TITLE) {
            Cinema.drawTitle(g, game.sceneTick);
            return;
        }
        if (game.screen == Game.Screen.INTRO) {
            Cinema.drawIntro(g, game.introScene, game.sceneTick);
            return;
        }
        Level level = game.level();
        g.drawImage(STAGES.computeIfAbsent(level, PixelArt::createStage), 0, 0, null);

        Graphics2D playfield = (Graphics2D) g.create();
        playfield.clipRect(0, 29, Game.WIDTH, 170);
        for (int i = 0; i < level.platforms().size(); i++) {
            Platform platform = level.platforms().get(i);
            if (platform.canDrop()) {
                drawFallingPlatform(playfield, platform, game.collapseAge(i));
            }
        }
        for (Vent vent : level.vents()) {
            drawVent(playfield, vent, game.tick);
        }
        drawAntenna(playfield, level.exitX(), level.exitY(), game.chipCount == level.chips().size());

        for (int i = 0; i < level.chips().size(); i++) {
            Chip chip = level.chips().get(i);
            if (!game.hasChip(i)) {
                int bounce = (game.tick / 12 + i) % 4;
                drawChip(playfield, chip.x(), chip.y() - Math.min(bounce, 4 - bounce), WHITE);
            }
        }
        double renderTick = Math.max(0, game.tick - 1 + progress);
        for (Sweeper sweeper : level.sweepers()) {
            drawSweeper(playfield, sweeper, renderTick);
        }
        if (game.invincible == 0 || game.invincible % 12 < 7) {
            SkuppsArt.drawRunner(playfield, game, progress);
        }
        playfield.dispose();
        drawHud(g, game);

        switch (game.screen) {
            case PAUSED -> drawCard(g, level.name(), "PAUSED", 3,
                    "R TO RESTART", "", "ENTER TO RESUME");
            case LEVEL_CLEAR -> {
                Level next = game.nextLevel();
                String hint = "SCORE " + score(game);
                if (!next.spikes().isEmpty()) {
                    hint = "CRACKED DECKS DROP / JUMP SPIKES";
                } else if (!next.vents().isEmpty()) {
                    hint = "WAIT FOR THE STEAM TO STOP";
                }
                drawCard(g, level.name(), "LEVEL CLEAR", 2, "NEXT - " + next.name(), hint, "ENTER TO CONTINUE");
            }
            case CLEARED -> drawCard(g, "HOME SIGNAL FOUND", "GAME CLEAR", 2,
                    "FINAL SCORE " + score(game), "NEXT TIME - A PLAYLIST.", "ENTER TO PLAY AGAIN");
            case GAME_OVER -> drawCard(g, "SIGNAL LOST", "GAME OVER", 3,
                    "FINAL SCORE " + score(game), "", "ENTER TO RETRY");
            case TITLE, INTRO, PLAYING -> { }
        }
    }

    private static BufferedImage createStage(Level level) {
        BufferedImage stage = new BufferedImage(Game.WIDTH, Game.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = stage.createGraphics();
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        drawBackdrop(g, level);
        for (Ladder ladder : level.ladders()) {
            fill(g, MID, ladder.x() - 5, ladder.top(), 1, ladder.bottom() - ladder.top());
            fill(g, MID, ladder.x() + 5, ladder.top(), 1, ladder.bottom() - ladder.top());
            for (int y = ladder.top() + 5; y < ladder.bottom(); y += 5) {
                fill(g, BRIGHT, ladder.x() - 4, y, 9, 1);
            }
        }
        for (Platform platform : level.platforms()) {
            if (!platform.canDrop()) {
                drawPlatform(g, platform, platform.y());
            }
        }
        for (Spikes spikes : level.spikes()) {
            drawSpikes(g, spikes);
        }
        g.dispose();
        return stage;
    }

    private static void drawBackdrop(Graphics2D g, Level level) {
        g.setColor(SHADOW);
        for (int x = 20; x < Game.WIDTH; x += 16) {
            for (int y = 39; y < 193; y += 8) {
                g.fillRect(x, y, 1, 1);
            }
        }
        if (level == Level.RELAY_WORKS) {
            drawRelayBanks(g);
        } else if (level == Level.STEAM_SHAFT) {
            drawSteamPipes(g);
        } else if (level == Level.STATIC_YARD) {
            drawSwitchyard(g);
        } else if (level == Level.ECHO_CORE) {
            drawEchoCore(g);
        } else {
            drawTowerBeams(g);
        }
        g.setColor(DIM);
        g.drawRect(5, 33, 309, 162);
        for (Platform platform : level.platforms()) {
            int y = platform.y();
            g.drawLine(5, y, 8, y);
            g.drawLine(311, y, 314, y);
        }
    }

    private static void drawTowerBeams(Graphics2D g) {
        for (int x : new int[]{28, 94, 157, 221, 294}) {
            g.drawLine(x, 35, x, 193);
            g.drawLine(x + 4, 35, x + 4, 193);
            for (int y = 41; y < 188; y += 6) {
                g.drawLine(x + 1, y + 3, x + 3, y);
            }
        }
    }

    private static void drawRelayBanks(Graphics2D g) {
        g.drawRect(20, 42, 279, 146);
        g.drawLine(20, 45, 299, 45);
        for (int x : new int[]{31, 94, 155, 215, 272}) {
            g.drawRect(x, 48, 16, 136);
            for (int y = 50; y < 176; y += 18) {
                g.drawRect(x + 3, y, 10, 7);
                g.drawLine(x + 5, y + 2, x + 11, y + 2);
                g.drawLine(x + 5, y + 5, x + 8, y + 5);
            }
        }
    }

    private static void drawSteamPipes(Graphics2D g) {
        for (int y : new int[]{45, 93, 164}) {
            g.drawRect(16, y, 287, 6);
        }
        for (int x : new int[]{37, 114, 198, 288}) {
            g.drawRect(x, 36, 7, 156);
            for (int y : new int[]{45, 93, 164}) {
                g.drawRect(x - 2, y - 2, 11, 10);
                g.drawLine(x, y + 3, x + 7, y + 3);
            }
        }
    }

    private static void drawSwitchyard(Graphics2D g) {
        for (int x : new int[]{24, 81, 146, 205, 279}) {
            g.drawRect(x, 38, 12, 151);
            for (int y = 44; y < 186; y += 14) {
                g.drawLine(x - 5, y, x + 17, y);
                g.drawLine(x + 2, y + 3, x + 10, y + 3);
            }
        }
        g.drawLine(18, 54, 300, 54);
        g.drawLine(18, 84, 300, 84);
    }

    private static void drawEchoCore(Graphics2D g) {
        for (int radius = 18; radius <= 72; radius += 18) {
            g.drawOval(160 - radius, 111 - radius, radius * 2, radius * 2);
        }
        g.drawLine(20, 111, 300, 111);
        g.drawLine(160, 38, 160, 187);
        g.drawRect(20, 39, 279, 146);
    }

    private static void drawHud(Graphics2D g, Game game) {
        text(g, Game.TITLE, 12, 6, 1, WHITE);
        text(g, game.levelNumber() + " / " + game.level().name(), 12, 17, 1, BRIGHT);
        drawChip(g, 140, 13, WHITE);
        text(g, game.chipCount + "/" + game.level().chips().size(), 150, 10, 1, WHITE);
        text(g, "SCORE", 205, 6, 1, BRIGHT);
        text(g, score(game), 205, 17, 1, WHITE);
        text(g, "LIVES", 274, 6, 1, BRIGHT);
        for (int i = 0; i < 3; i++) {
            sprite(g, HEART, 274 + i * 10, 17, game.lives > i ? WHITE : DIM, false, 1);
        }
        fill(g, DIM, 0, 28, Game.WIDTH, 1);
        fill(g, DIM, 0, 199, Game.WIDTH, 1);
        text(g, "ARROWS MOVE / CLIMB", 12, 208, 1, BRIGHT);
        text(g, "SPACE JUMP", 151, 208, 1, BRIGHT);
        text(g, "ESC PAUSE", 254, 208, 1, BRIGHT);
    }

    private static String score(Game game) {
        String value = Integer.toString(game.score);
        return "0".repeat(Math.max(0, 5 - value.length())) + value;
    }

    private static void drawPlatform(Graphics2D g, Platform platform, int y) {
        int width = platform.right() - platform.left();
        int x = platform.left();
        fill(g, WHITE, x, y, width, 1);
        fill(g, DIM, x, y + 1, width, 5);
        fill(g, MID, x, y + 6, width, 1);
        g.setColor(BRIGHT);
        for (int bolt = x + 4; bolt < platform.right() - 4; bolt += 10) {
            g.drawLine(bolt, y + 5, bolt + 3, y + 2);
        }
    }

    private static void drawFallingPlatform(Graphics2D g, Platform platform, int age) {
        int y = platform.y();
        boolean dropping = age >= platform.dropDelay();
        if (dropping) {
            int elapsed = age - platform.dropDelay();
            y += 2 * elapsed + elapsed * elapsed / 8;
            for (int slot = platform.left(); slot < platform.right() - 3; slot += 7) {
                fill(g, DIM, slot, platform.y(), 3, 1);
            }
        }
        if (y >= 199) {
            return;
        }
        drawPlatform(g, platform, y);
        int center = (platform.left() + platform.right()) / 2;
        g.setColor(BLACK);
        g.drawPolyline(new int[]{center - 3, center + 1, center - 1, center + 3},
                new int[]{y, y + 2, y + 4, y + 6}, 4);
        if (age >= 0 && !dropping) {
            int shake = (age / 5) % 2;
            fill(g, BRIGHT, platform.left() + 3, y + 3, 4, 2);
            fill(g, BRIGHT, platform.right() - 7, y + 3, 4, 2);
            fill(g, MID, center - 5, y + 8 + shake, 2, 1);
            fill(g, MID, center + 4, y + 10 - shake, 1, 2);
        }
    }

    private static void drawSpikes(Graphics2D g, Spikes spikes) {
        int floor = spikes.y();
        g.setColor(WHITE);
        for (int x = spikes.left(); x < spikes.right(); x += 6) {
            int right = Math.min(x + 6, spikes.right());
            g.fillPolygon(new int[]{x, (x + right) / 2, right},
                    new int[]{floor, floor - Spikes.HEIGHT, floor}, 3);
        }
    }

    private static void drawAntenna(Graphics2D g, int x, int y, boolean active) {
        Color signal = active ? WHITE : MID;
        fill(g, BRIGHT, x - 5, y - 2, 11, 2);
        fill(g, WHITE, x, y - 12, 1, 11);
        fill(g, signal, x - 1, y - 15, 3, 3);
        g.setColor(signal);
        g.drawLine(x - 4, y - 16, x - 4, y - 12);
        g.drawLine(x + 4, y - 16, x + 4, y - 12);
        g.drawLine(x - 7, y - 18, x - 7, y - 10);
        g.drawLine(x + 7, y - 18, x + 7, y - 10);
    }

    private static void drawChip(Graphics2D g, int x, int y, Color color) {
        g.setColor(color);
        g.drawPolygon(new int[]{x, x + 4, x, x - 4}, new int[]{y - 4, y, y + 4, y}, 4);
        fill(g, color, x, y - 1, 1, 3);
    }

    private static void drawSweeper(Graphics2D g, Sweeper sweeper, double tick) {
        double x = sweeper.x(tick);
        int eye = sweeper.x(tick + 0.25) >= x ? 2 : -2;
        int tread = (int) (x / 2) % 2;
        Graphics2D robot = (Graphics2D) g.create();
        robot.translate(x, sweeper.y());
        fill(robot, BLACK, -5, -7, 11, 7);
        fill(robot, MID, -5, -7, 11, 1);
        fill(robot, BRIGHT, -6, -6, 13, 4);
        fill(robot, BLACK, -3, -5, 7, 2);
        fill(robot, WHITE, eye, -5, 1, 2);
        fill(robot, MID, -5, -2, 11, 2);
        fill(robot, WHITE, -4 + tread, -2, 2, 2);
        fill(robot, WHITE, 2 + tread, -2, 2, 2);
        robot.dispose();
    }

    private static void drawVent(Graphics2D g, Vent vent, int tick) {
        int x = vent.x();
        int y = vent.y();
        int left = x - Vent.HALF_WIDTH;
        int width = Vent.HALF_WIDTH * 2 + 1;
        Vent.Phase phase = vent.phase(tick);
        fill(g, BLACK, left, y, width, 6);
        fill(g, BRIGHT, left, y, width, 1);
        for (int slot = left + 2; slot < left + width - 1; slot += 4) {
            fill(g, phase == Vent.Phase.IDLE ? MID : WHITE, slot, y + 2, 2, 2);
        }

        if (phase == Vent.Phase.WARNING) {
            int rise = (tick / 4) % 4;
            fill(g, BRIGHT, x - 4, y - 4 - rise, 3, 2);
            fill(g, MID, x + 2, y - 8 - rise, 3, 2);
        } else if (phase == Vent.Phase.ACTIVE) {
            int top = y - Vent.STEAM_HEIGHT;
            fill(g, MID, left, top, width, Vent.STEAM_HEIGHT);
            for (int row = 0; row < Vent.STEAM_HEIGHT; row += 4) {
                int shift = (tick / 3 + row / 4) % 4;
                fill(g, WHITE, left + shift, top + row, width - 4, 2);
            }
        }
    }

    private static void drawCard(Graphics2D g, String heading, String title, int size,
                                 String lineOne, String lineTwo, String action) {
        fill(g, SHADOW, 59, 52, 210, 133);
        fill(g, BLACK, 55, 48, 210, 133);
        g.setColor(WHITE);
        g.drawRect(55, 48, 209, 132);
        drawChip(g, 74, 62, MID);
        drawChip(g, 246, 62, MID);
        centered(g, heading, 59, 1, BRIGHT);
        centered(g, title, 79, size, MID);
        centered(g, title, 77, size, WHITE);
        centered(g, lineOne, 114, 1, WHITE);
        centered(g, lineTwo, 127, 1, BRIGHT);
        int buttonWidth = action.length() * 6 + 17;
        fill(g, WHITE, (Game.WIDTH - buttonWidth) / 2, 149, buttonWidth, 19);
        centered(g, action, 155, 1, BLACK);
    }

    static BufferedImage icon() {
        BufferedImage icon = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = icon.createGraphics();
        fill(g, BLACK, 0, 0, 32, 32);
        SkuppsArt.drawStanding(g, 3, 4, 2);
        g.dispose();
        return icon;
    }

    private static void sprite(Graphics2D g, String[] rows, int x, int y, Color color, boolean mirror, int scale) {
        g.setColor(color);
        for (int row = 0; row < rows.length; row++) {
            int width = rows[row].length();
            for (int column = 0; column < width; column++) {
                if (rows[row].charAt(column) == '#') {
                    int offset = mirror ? width - 1 - column : column;
                    g.fillRect(x + offset * scale, y + row * scale, scale, scale);
                }
            }
        }
    }

    static void centered(Graphics2D g, String value, int y, int scale, Color color) {
        int width = (value.length() * 6 - 1) * scale;
        text(g, value, (Game.WIDTH - width) / 2, y, scale, color);
    }

    static void text(Graphics2D g, String value, int x, int y, int scale, Color color) {
        g.setColor(color);
        for (int index = 0; index < value.length(); index++) {
            int glyph = GLYPHS.indexOf(value.charAt(index));
            if (glyph < 0) {
                continue;
            }
            for (int row = 0; row < 7; row++) {
                int pixels = FONT[glyph][row];
                for (int column = 0; column < 5; column++) {
                    if ((pixels & (16 >> column)) != 0) {
                        g.fillRect(x + (index * 6 + column) * scale, y + row * scale, scale, scale);
                    }
                }
            }
        }
    }

    private static int[][] decodeFont(String... glyphs) {
        int[][] rows = new int[glyphs.length][7];
        for (int glyph = 0; glyph < glyphs.length; glyph++) {
            for (int row = 0; row < 7; row++) {
                rows[glyph][row] = Integer.parseInt(glyphs[glyph], 2 * row, 2 * row + 2, 16);
            }
        }
        return rows;
    }

    static void fill(Graphics2D g, Color color, int x, int y, int width, int height) {
        g.setColor(color);
        g.fillRect(x, y, width, height);
    }
}
