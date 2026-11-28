package si.um.feri.momcilovic.net;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Line based TCP connection. A background thread reads lines into a queue
 * which the screens poll from render(), so no UI work happens on the network thread.
 */
public class NetConnection {

    public static final String LEAVE = "LEAVE";

    /** Longest protocol line we accept. Real messages are far shorter; a peer sending more is cut off. */
    public static final int MAX_LINE_LENGTH = 256;

    private final Socket socket;
    private final PrintWriter out;
    private final ConcurrentLinkedQueue<String> inbox = new ConcurrentLinkedQueue<>();
    private volatile boolean closed = false;

    public NetConnection(Socket socket) throws IOException {
        this.socket = socket;
        socket.setTcpNoDelay(true);
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        final BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = readLine(in, MAX_LINE_LENGTH)) != null) {
                    inbox.add(line);
                }
            } catch (IOException e) {
                // connection dropped or the peer broke the protocol; the game treats both as the opponent leaving
                System.err.println("LAN connection closed: " + e.getMessage());
            }
            closed = true;
            inbox.add(LEAVE);
        }, "net-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /**
     * Reads one line ending in LF or CRLF without ever buffering more than {@code maxLength} chars,
     * so a misbehaving peer cannot exhaust memory with one endless line.
     * @return the line, or null at end of stream
     * @throws IOException if the line is longer than {@code maxLength}
     */
    static String readLine(Reader in, int maxLength) throws IOException {
        StringBuilder sb = new StringBuilder();
        int ch;
        while ((ch = in.read()) != -1) {
            if (ch == '\n') {
                return stripCarriageReturn(sb);
            }
            if (sb.length() >= maxLength) {
                throw new IOException("line longer than " + maxLength + " characters");
            }
            sb.append((char) ch);
        }
        return sb.length() == 0 ? null : stripCarriageReturn(sb);
    }

    private static String stripCarriageReturn(StringBuilder sb) {
        int len = sb.length();
        return len > 0 && sb.charAt(len - 1) == '\r' ? sb.substring(0, len - 1) : sb.toString();
    }

    public synchronized void send(String line) {
        if (!closed) {
            out.println(line);
        }
    }

    /** @return next received line or null if there is none. */
    public String poll() {
        return inbox.poll();
    }

    public boolean isClosed() {
        return closed;
    }

    public void close() {
        if (!closed) {
            send(LEAVE);
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
