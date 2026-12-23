package io.github.seandettmann.schoolbag.core;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * T138: the loading listener on a free loopback port takes the mod's message, ignores anything else, and frees
 * the port when finished.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LoadCheck
 */
public final class LoadCheck {
    static int failures = 0;

    static void expect(String what, boolean ok) {
        if (!ok) failures++;
        System.out.println((ok ? "ok   " : "FAIL ") + what);
    }

    public static void main(String[] a) throws Exception {
        InetAddress lo = InetAddress.getByName("127.0.0.1");
        int port;
        try (DatagramSocket s = new DatagramSocket(0, lo)) { port = s.getLocalPort(); }
        Semaphore heard = new Semaphore(0);
        LoadListener l = new LoadListener(port, heard::release);
        l.start();
        try (DatagramSocket out = new DatagramSocket()) {
            boolean got = false;
            for (int i = 0; i < 20 && !got; i++) {   // until the thread has bound the port
                send(out, lo, port, "schoolbag loading 0.7.12");
                got = heard.tryAcquire(100, TimeUnit.MILLISECONDS);
            }
            expect("the mod's message is heard", got);
            Thread.sleep(200);
            heard.drainPermits();
            send(out, lo, port, "hello");
            send(out, lo, port, "schoolbag");
            expect("other payloads are ignored", !heard.tryAcquire(300, TimeUnit.MILLISECONDS));
            send(out, lo, port, "schoolbag loading x");
            expect("still listening after them", heard.tryAcquire(2, TimeUnit.SECONDS));
        }
        l.finish();
        l.join(2000);
        expect("finish ends the thread", !l.isAlive());
        try (DatagramSocket s = new DatagramSocket(port, lo)) { expect("and frees the port", true); }
        if (failures > 0) System.exit(1);
    }

    private static void send(DatagramSocket s, InetAddress to, int port, String text) throws Exception {
        byte[] b = text.getBytes(StandardCharsets.US_ASCII);
        s.send(new DatagramPacket(b, b.length, to, port));
    }
}
