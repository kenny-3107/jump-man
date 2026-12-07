package jumpman;

import java.util.List;

record Level(String name, int spawnX, int exitX, int exitY, List<Platform> platforms,
             List<Ladder> ladders, List<Chip> chips, List<Sweeper> sweepers, List<Vent> vents,
             List<Spikes> spikes) {
    // List platforms from the ground to the roof. Split decks use two platforms at the same height.
    static final Level SIGNAL_TOWER = new Level(
            "SIGNAL TOWER", 28, 291, 67,
            List.of(new Platform(14, 306, 184), new Platform(44, 306, 145),
                    new Platform(14, 274, 106), new Platform(151, 306, 67)),
            List.of(new Ladder(274, 145, 184), new Ladder(68, 106, 145), new Ladder(236, 67, 106)),
            List.of(new Chip(211, 176), new Chip(118, 137), new Chip(174, 98)),
            List.of(new Sweeper(104, 234, 184, 1.12, 45), new Sweeper(128, 232, 145, 1.18, 67),
                    new Sweeper(91, 196, 106, 1.20, 23), new Sweeper(248, 270, 67, 0.94, 6)),
            List.of(), List.of());

    static final Level RELAY_WORKS = new Level(
            "RELAY WORKS", 28, 214, 67,
            List.of(new Platform(14, 306, 184), new Platform(32, 133, 145), new Platform(167, 306, 145),
                    new Platform(14, 125, 106), new Platform(158, 287, 106), new Platform(14, 230, 67)),
            List.of(new Ladder(80, 145, 184), new Ladder(269, 106, 145), new Ladder(48, 67, 106)),
            List.of(new Chip(64, 176), new Chip(208, 137), new Chip(104, 98), new Chip(192, 59)),
            List.of(new Sweeper(114, 233, 184, 1.12, 34), new Sweeper(205, 246, 145, 1.30, 12),
                    new Sweeper(178, 234, 106, 1.30, 31), new Sweeper(76, 99, 106, 1.05, 5),
                    new Sweeper(106, 172, 67, 1.30, 17)),
            List.of(), List.of());

    static final Level STEAM_SHAFT = new Level(
            "STEAM SHAFT", 28, 293, 68,
            List.of(new Platform(14, 306, 184), new Platform(85, 306, 142),
                    new Platform(14, 144, 100), new Platform(177, 270, 100), new Platform(205, 306, 68)),
            List.of(new Ladder(248, 142, 184), new Ladder(105, 100, 142), new Ladder(246, 68, 100)),
            List.of(new Chip(123, 176), new Chip(138, 134), new Chip(187, 92), new Chip(286, 60)),
            List.of(new Sweeper(156, 206, 184, 1.30, 18), new Sweeper(205, 226, 142, 1.32, 7),
                    new Sweeper(208, 228, 100, 1.18, 8)),
            List.of(new Vent(92, 184, 6), new Vent(172, 142, 54), new Vent(269, 68, 90)), List.of());

    static final Level STATIC_YARD = new Level(
            "STATIC YARD", 28, 294, 67,
            List.of(new Platform(14, 306, 184), new Platform(20, 101, 145),
                    new Platform(116, 158, 145, 46), new Platform(181, 306, 145),
                    new Platform(14, 277, 106), new Platform(45, 306, 67)),
            List.of(new Ladder(90, 145, 184), new Ladder(260, 106, 145), new Ladder(64, 67, 106)),
            List.of(new Chip(83, 176), new Chip(136, 137), new Chip(153, 98), new Chip(258, 59)),
            List.of(new Sweeper(207, 239, 145, 1.22, 8), new Sweeper(98, 133, 106, 1.27, 11),
                    new Sweeper(143, 199, 67, 1.34, 25)),
            List.of(), List.of(new Spikes(51, 69, 184), new Spikes(178, 197, 106)));

    static final Level ECHO_CORE = new Level(
            "ECHO CORE", 28, 30, 67,
            List.of(new Platform(14, 306, 184), new Platform(20, 104, 145),
                    new Platform(128, 175, 145, 32), new Platform(199, 306, 145),
                    new Platform(14, 138, 106), new Platform(173, 297, 106), new Platform(14, 306, 67)),
            List.of(new Ladder(241, 145, 184), new Ladder(64, 106, 145), new Ladder(249, 67, 106)),
            List.of(new Chip(109, 176), new Chip(152, 137), new Chip(184, 98),
                    new Chip(183, 59), new Chip(43, 59)),
            List.of(new Sweeper(141, 184, 184, 1.39, 12), new Sweeper(84, 111, 106, 1.37, 16),
                    new Sweeper(147, 169, 67, 1.46, 3)),
            List.of(new Vent(216, 145, 61), new Vent(214, 67, 31), new Vent(110, 67, 103)),
            List.of(new Spikes(78, 100, 184), new Spikes(207, 224, 106), new Spikes(61, 80, 67)));

    record Platform(int left, int right, int y, int dropDelay) {
        Platform(int left, int right, int y) {
            this(left, right, y, 0);
        }

        boolean canDrop() {
            return dropDelay > 0;
        }

        boolean supports(double x, int halfWidth) {
            return x + halfWidth > left && x - halfWidth < right;
        }
    }

    record Ladder(int x, int top, int bottom) {}
    record Chip(int x, int y) {}
    record Spikes(int left, int right, int y) {
        static final int HEIGHT = 6;
    }

    record Sweeper(int left, int right, int y, double speed, int offset) {
        double x(double tick) {
            int range = right - left;
            double distance = (offset + tick * speed) % (2 * range);
            return left + range - Math.abs(range - distance);
        }
    }

    record Vent(int x, int y, int offset) {
        static final int HALF_WIDTH = 8;
        static final int STEAM_HEIGHT = 34;
        private static final int CYCLE_TICKS = 160;
        private static final int WARNING_START = 88;
        private static final int ACTIVE_START = 115;

        enum Phase { IDLE, WARNING, ACTIVE }

        Phase phase(int tick) {
            int elapsed = Math.floorMod(tick + offset, CYCLE_TICKS);
            if (elapsed < WARNING_START) {
                return Phase.IDLE;
            }
            return elapsed < ACTIVE_START ? Phase.WARNING : Phase.ACTIVE;
        }
    }
}
