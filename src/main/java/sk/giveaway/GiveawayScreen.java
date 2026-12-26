package sk.giveaway;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    private Giveaway.Phase shown;

    public GiveawayScreen() { super(Component.literal("Giveaways")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        shown = Giveaway.phase;
        int cx = width / 2;
        if (shown == Giveaway.Phase.SETUP) {
            int i = 0;
            for (Giveaway.Game g : Giveaway.Game.values()) {
                String label = (g == Giveaway.game ? "> " : "") + g.title;
                button(label, cx - 152 + (i % 2) * 154, 28 + (i / 2) * 22, 150, () -> { Giveaway.game = g; rebuildWidgets(); });
                i++;
            }
            field(cx, 84, Giveaway.channel, v -> Giveaway.channel = v);
            field(cx, 108, Giveaway.prize, v -> Giveaway.prize = v);
            field(cx, 132, Giveaway.seconds, v -> Giveaway.seconds = v);
            button("Pripojit Twitch", cx - 152, 160, 150, () -> TwitchChat.connect(Giveaway.channel));
            button("START GIVEAWAY", cx + 2, 160, 150, () -> { Giveaway.start(); rebuildWidgets(); });
        } else if (shown == Giveaway.Phase.JOINING) {
            button("Losovat hned", cx - 152, height - 30, 150, Giveaway::draw);
            button("Zrusit", cx + 2, height - 30, 150, Giveaway::reset);
        } else if (shown == Giveaway.Phase.DONE) {
            button("Losovat znova", cx - 152, height - 30, 150, Giveaway::draw);
            button("Novy giveaway", cx + 2, height - 30, 150, Giveaway::reset);
        }
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private void field(int cx, int y, String value, java.util.function.Consumer<String> save) {
        EditBox box = new EditBox(font, cx - 60, y, 212, 20, Component.empty());
        box.setMaxLength(60);
        box.setValue(value);
        box.setResponder(save);
        addRenderableWidget(box);
    }

    @Override
    public void tick() {
        if (shown != Giveaway.phase) rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int cx = width / 2;
        g.centeredText(font, "GIVEAWAYS - " + Giveaway.game.title, cx, 10, 0xFFFFD700);
        switch (Giveaway.phase) {
            case SETUP -> {
                g.text(font, "Twitch kanal", cx - 152, 90, 0xFFFFFFFF);
                g.text(font, "Prize", cx - 152, 114, 0xFFFFFFFF);
                g.text(font, "Time (sekundy)", cx - 152, 138, 0xFFFFFFFF);
                g.centeredText(font, TwitchChat.status, cx, 188, 0xFFAAAAAA);
            }
            case JOINING -> {
                long left = Math.max(0, (Giveaway.endsAt - System.currentTimeMillis() + 999) / 1000);
                g.centeredText(font, "Prize: " + Giveaway.prize, cx, 32, 0xFFFFFFFF);
                g.centeredText(font, "Napis !join do chatu   " + left + "s", cx, 48, 0xFF55FF55);
                g.centeredText(font, "Prihlaseni: " + Giveaway.players.size(), cx, 64, 0xFFFFFFFF);
                g.centeredText(font, TwitchChat.status, cx, 78, 0xFFAAAAAA);
                List<String> list = new ArrayList<>(Giveaway.players);
                int from = Math.max(0, list.size() - 24);
                for (int i = from; i < list.size(); i++) {
                    int n = i - from;
                    g.text(font, list.get(i), cx - 150 + (n % 3) * 105, 94 + (n / 3) * 11, 0xFFCCCCCC);
                }
            }
            case PLAYING, DONE -> game(g, cx);
        }
    }

    private void game(GuiGraphicsExtractor g, int cx) {
        boolean done = Giveaway.phase == Giveaway.Phase.DONE;
        double t = done ? 1 : Math.min(1, (System.currentTimeMillis() - Giveaway.playStart) / (double) Giveaway.PLAY_MS);
        List<String> f = Giveaway.finalists;
        int n = f.size(), win = f.indexOf(Giveaway.winner);
        switch (Giveaway.game) {
            case WHEEL -> {
                double eased = 1 - Math.pow(1 - t, 3);
                int active = (int) Math.floor(eased * (n * 6 + win)) % n;
                int cy = height / 2 - 4, r = Math.max(50, height / 2 - 55);
                for (int i = 0; i < n; i++) {
                    double a = 2 * Math.PI * i / n - Math.PI / 2;
                    int x = cx + (int) (Math.cos(a) * r * 1.6), y = cy + (int) (Math.sin(a) * r);
                    int w = font.width(f.get(i)) / 2 + 4;
                    g.fill(x - w, y - 3, x + w, y + 10, i == active ? 0xFFE0A000 : 0xAA333355);
                    g.centeredText(font, f.get(i), x, y, 0xFFFFFFFF);
                }
                g.centeredText(font, f.get(active), cx, cy, 0xFFFFFF55);
            }
            case STAND -> {
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < n; i++) if (i != win) order.add(i);
                int out = (int) Math.floor(t * order.size());
                for (int i = 0; i < n; i++) {
                    boolean dead = order.subList(0, out).contains(i);
                    int x = cx - 155 + (i % 3) * 105, y = 34 + (i / 3) * 18;
                    g.fill(x, y, x + 100, y + 15, dead ? 0xAA661111 : 0xAA116611);
                    g.centeredText(font, dead ? "X " + f.get(i) : f.get(i), x + 50, y + 4, dead ? 0xFF888888 : 0xFFFFFFFF);
                }
            }
            case HORSE, BOAT -> {
                boolean boat = Giveaway.game == Giveaway.Game.BOAT;
                int left = cx - 150, right = cx + 150;
                for (int i = 0; i < n; i++) {
                    int y = 30 + i * 20;
                    double end = i == win ? 1 : 0.72 + (i * 7 % n) * 0.2 / n;
                    double p = end * t + Math.sin(t * 12 + i * 2) * 0.07 * Math.sin(Math.PI * t);
                    p = Math.max(0, Math.min(i == win ? 1 : 0.96, p));
                    int x = left + (int) (p * 286);
                    g.fill(left, y, right, y + 17, boat ? 0xAA1D4E89 : 0xAA5A3D1E);
                    g.fill(right - 2, y, right, y + 17, 0xFFFFFFFF);
                    if (boat) {
                        g.fill(x, y + 9, x + 14, y + 14, 0xFFB5763A);
                        g.fill(x + 6, y + 2, x + 8, y + 9, 0xFFFFFFFF);
                    } else {
                        g.fill(x, y + 6, x + 10, y + 12, 0xFFC68642);
                        g.fill(x + 9, y + 2, x + 13, y + 8, 0xFFC68642);
                        g.fill(x + 1, y + 12, x + 3, y + 16, 0xFF3B2410);
                        g.fill(x + 8, y + 12, x + 10, y + 16, 0xFF3B2410);
                    }
                    g.text(font, f.get(i), left + 18, y + 1, 0xFFFFFFFF);
                }
            }
        }
        if (done) g.centeredText(font, "VYHRAL: " + Giveaway.winner + "  |  " + Giveaway.prize, cx, height - 45, 0xFF55FF55);
    }
}
