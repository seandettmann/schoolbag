package io.github.seandettmann.schoolbag.core;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

/**
 * T138, temporary test support (remove it or replace it with the real feature): waits on loopback for the one
 * datagram the mod sends as the game loads it, on a thread of its own. Anything else is ignored. If the port is
 * taken (an app window still closing, say) it tries again every second.
 */
public final class LoadListener extends Thread {
    public static final int PORT = 8090;
    static final String PREFIX = "schoolbag loading ";

    private final int port;
    private final Runnable heard;
    private volatile boolean running = true;
    private volatile DatagramSocket socket;

    public LoadListener(int port, Runnable heard) {
        super("schoolbag-load");
        this.port = port;
        this.heard = heard;
        setDaemon(true);
    }

    /** Stops listening and frees the port. */
    public void finish() {
        running = false;
        interrupt();
        DatagramSocket s = socket;
        if (s != null) s.close();
    }

    @Override public void run() {
        byte[] buf = new byte[64];
        byte[] prefix = PREFIX.getBytes(StandardCharsets.US_ASCII);
        while (running) {
            try (DatagramSocket s = new DatagramSocket(port, InetAddress.getByName("127.0.0.1"))) {
                socket = s;
                while (running) {
                    DatagramPacket p = new DatagramPacket(buf, buf.length);
                    s.receive(p);
                    if (startsWith(buf, p.getLength(), prefix)) heard.run();
                }
            } catch (Exception e) {
                if (!running) return;
                try { Thread.sleep(1000); } catch (InterruptedException ignored) { }
            }
        }
    }

    private static boolean startsWith(byte[] b, int length, byte[] prefix) {
        if (length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) if (b[i] != prefix[i]) return false;
        return true;
    }
}
