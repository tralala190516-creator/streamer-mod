package sk.giveaway;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLSocketFactory;
import net.minecraft.client.Minecraft;

/** Iba cita chat (anonymne, bez hesla a tokenu). */
public final class TwitchChat {
    private static volatile Socket socket;
    private static volatile int session;
    public static volatile String status = "Nepripojene";

    public static void connect(String channel) {
        String name = channel.trim().toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (name.isEmpty()) { status = "Zadaj meno kanala"; return; }
        close();
        int my = ++session;
        status = "Pripajam...";
        Thread thread = new Thread(() -> run(name, my), "twitch-chat");
        thread.setDaemon(true);
        thread.start();
    }

    private static void close() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
    }

    private static void run(String channel, int my) {
        try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
            socket = s;
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            Writer out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
            out.write("NICK justinfan" + (10000 + (int) (Math.random() * 80000)) + "\r\nJOIN #" + channel + "\r\n");
            out.flush();
            String line;
            while (my == session && (line = in.readLine()) != null) {
                if (line.startsWith("PING")) {
                    out.write("PONG :tmi.twitch.tv\r\n");
                    out.flush();
                    continue;
                }
                if (line.contains(" JOIN #")) status = "Pripojene: " + channel;
                int msg = line.indexOf(" PRIVMSG #");
                int bang = line.indexOf('!');
                if (msg < 0 || bang < 1) continue;
                int text = line.indexOf(" :", msg);
                if (text < 0) continue;
                String user = line.substring(1, bang);
                if (line.substring(text + 2).trim().equalsIgnoreCase("!join"))
                    Minecraft.getInstance().execute(() -> Giveaway.join(user));
            }
            if (my == session) status = "Odpojene, klikni Pripojit";
        } catch (IOException e) {
            if (my == session) status = "Chyba pripojenia";
        }
    }
}
