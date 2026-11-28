package si.um.feri.momcilovic.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;

import org.junit.jupiter.api.Test;

class NetConnectionTest {

    private static final int MAX = NetConnection.MAX_LINE_LENGTH;

    @Test
    void readsLfAndCrlfLines() throws IOException {
        Reader in = new StringReader("SHOT 1 2\nRESULT 1 2 HIT\r\nPASS");

        assertEquals("SHOT 1 2", NetConnection.readLine(in, MAX));
        assertEquals("RESULT 1 2 HIT", NetConnection.readLine(in, MAX));
        assertEquals("PASS", NetConnection.readLine(in, MAX));
        assertNull(NetConnection.readLine(in, MAX));
    }

    @Test
    void emptyLineIsReturnedAsEmptyString() throws IOException {
        Reader in = new StringReader("\nREADY\n");

        assertEquals("", NetConnection.readLine(in, MAX));
        assertEquals("READY", NetConnection.readLine(in, MAX));
        assertNull(NetConnection.readLine(in, MAX));
    }

    @Test
    void lineOfExactlyMaxLengthIsAccepted() throws IOException {
        String line = repeat('a', MAX);
        assertEquals(line, NetConnection.readLine(new StringReader(line + "\n"), MAX));
    }

    @Test
    void lineLongerThanMaxIsRejected() {
        String line = repeat('a', MAX + 1);
        assertThrows(IOException.class, () -> NetConnection.readLine(new StringReader(line + "\n"), MAX));
    }

    @Test
    void endlessLineWithoutNewlineStopsAtTheLimit() {
        // a peer streaming data without ever sending a newline must not make us buffer it all
        Reader endless = new Reader() {
            private long served;

            @Override
            public int read(char[] buf, int off, int len) {
                for (int i = 0; i < len; i++) {
                    buf[off + i] = 'x';
                }
                served += len;
                if (served > 10L * MAX) {
                    throw new AssertionError("reader kept consuming past the limit");
                }
                return len;
            }

            @Override
            public void close() {
            }
        };
        assertThrows(IOException.class, () -> NetConnection.readLine(endless, MAX));
    }

    private static String repeat(char ch, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(ch);
        }
        return sb.toString();
    }
}
