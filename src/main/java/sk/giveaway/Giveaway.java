package sk.giveaway;

import java.util.*;

/** Stav giveaway. Bezi dalej aj ked zavries GUI. */
public final class Giveaway {
    public enum Game { WHEEL("Spin the Wheel", 16), STAND("Last to Stand", 24), HORSE("Horse Racing", 8), BOAT("Boat Racing", 8);
        public final String title; public final int max;
        Game(String title, int max) { this.title = title; this.max = max; }
    }
    public enum Phase { SETUP, JOINING, PLAYING, DONE }

    public static final long PLAY_MS = 12000;
    public static Game game = Game.WHEEL;
    public static Phase phase = Phase.SETUP;
    public static String channel = "", prize = "", seconds = "60", winner = "";
    public static final Set<String> players = new LinkedHashSet<>();
    public static final List<String> finalists = new ArrayList<>();
    public static long endsAt, playStart;
    private static final Random RANDOM = new Random();

    public static void start() {
        int time;
        try { time = Integer.parseInt(seconds.trim()); } catch (NumberFormatException e) { time = 60; }
        players.clear();
        finalists.clear();
        winner = "";
        endsAt = System.currentTimeMillis() + Math.max(5, Math.min(time, 3600)) * 1000L;
        phase = Phase.JOINING;
    }

    public static void join(String user) {
        if (phase == Phase.JOINING) players.add(user);
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        if (phase == Phase.JOINING && now >= endsAt) draw();
        if (phase == Phase.PLAYING && now - playStart >= PLAY_MS) phase = Phase.DONE;
    }

    /** Vyherca je nahodny zo vsetkych prihlasenych, animacia ho len ukaze. */
    public static void draw() {
        if (players.isEmpty()) { phase = Phase.SETUP; return; }
        List<String> all = new ArrayList<>(players);
        Collections.shuffle(all, RANDOM);
        winner = all.get(0);
        finalists.clear();
        finalists.addAll(all.subList(0, Math.min(all.size(), game.max)));
        Collections.shuffle(finalists, RANDOM);
        playStart = System.currentTimeMillis();
        phase = Phase.PLAYING;
    }

    public static void reset() {
        phase = Phase.SETUP;
        players.clear();
    }
}
