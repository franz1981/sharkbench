import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Dependency-free h2c (prior knowledge) client. On stream 1 it sends:
//   HEADERS, DATA(part1), [DATA(length 0, no END_STREAM)], DATA(part2, END_STREAM)
// usage: java RawH2Client.java <port> <path> <empty|control> <part1Len> <part2Len> <runs> <delayMs> [log]
public class RawH2Client {
    static boolean log;

    static void frame(OutputStream out, int type, int flags, int stream, byte[] p) throws IOException {
        byte[] f = new byte[9 + p.length];
        f[0] = (byte) (p.length >> 16); f[1] = (byte) (p.length >> 8); f[2] = (byte) p.length;
        f[3] = (byte) type; f[4] = (byte) flags;
        f[5] = (byte) (stream >> 24); f[6] = (byte) (stream >> 16); f[7] = (byte) (stream >> 8); f[8] = (byte) stream;
        System.arraycopy(p, 0, f, 9, p.length);
        out.write(f); // one write() syscall per frame
        if (log) System.out.println("SENT frame type=" + type + " flags=0x" + Integer.toHexString(flags) + " stream=" + stream
                + " length=" + p.length + " header-hex=" + HexFormat.of().formatHex(f, 0, 9));
    }

    static void lit(ByteArrayOutputStream b, String name, String value) {
        b.write(0x00); b.write(name.length()); b.writeBytes(name.getBytes(StandardCharsets.US_ASCII));
        b.write(value.length()); b.writeBytes(value.getBytes(StandardCharsets.US_ASCII));
    }

    static String once(int port, String path, boolean empty, byte[] p1, byte[] p2, long delay) throws Exception {
        try (Socket s = new Socket("127.0.0.1", port)) {
            s.setTcpNoDelay(true);
            s.setSoTimeout(10_000);
            OutputStream out = s.getOutputStream();
            DataInputStream in = new DataInputStream(s.getInputStream());
            out.write("PRI * HTTP/2.0\r\n\r\nSM\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            frame(out, 4, 0, 0, new byte[0]); // SETTINGS
            ByteArrayOutputStream hb = new ByteArrayOutputStream(); // HPACK, literals without indexing
            hb.write(0x83); // :method POST
            hb.write(0x86); // :scheme http
            lit(hb, ":path", path);
            lit(hb, ":authority", "127.0.0.1:" + port);
            lit(hb, "content-type", "text/plain");
            frame(out, 1, 0x4, 1, hb.toByteArray()); // HEADERS, END_HEADERS
            Thread.sleep(delay);
            frame(out, 0, 0, 1, p1); // DATA part1
            Thread.sleep(delay);
            if (empty) {
                frame(out, 0, 0, 1, new byte[0]); // empty DATA, no END_STREAM
                Thread.sleep(delay);
            }
            frame(out, 0, 0x1, 1, p2); // DATA part2, END_STREAM
            StringBuilder sb = new StringBuilder();
            try {
                while (true) {
                    int len = (in.readUnsignedByte() << 16) | in.readUnsignedShort();
                    int type = in.readUnsignedByte(), flags = in.readUnsignedByte(), stream = in.readInt() & 0x7fffffff;
                    byte[] p = in.readNBytes(len);
                    if (type == 4 && (flags & 1) == 0) frame(out, 4, 1, 0, new byte[0]); // SETTINGS ack
                    else if (type == 1 && stream == 1) {
                        int o = (flags & 0x20) != 0 ? 5 : 0; // skip PRIORITY fields
                        sb.append(p[o] == (byte) 0x88 ? "status=200 " : "status-hpack=" + HexFormat.of().formatHex(p, o, Math.min(o + 8, p.length)) + " ");
                    }
                    else if (type == 0 && stream == 1) sb.append(new String(p, StandardCharsets.UTF_8));
                    else if (type == 3) { sb.append("RST_STREAM error=" + (((p[2] & 0xff) << 8) | (p[3] & 0xff))); break; }
                    else if (type == 7) { sb.append("GOAWAY error=" + (((p[6] & 0xff) << 8) | (p[7] & 0xff))); break; }
                    if (stream == 1 && (type == 0 || type == 1) && (flags & 1) != 0) break;
                }
            } catch (IOException e) {
                sb.append(" CLIENT-READ-ERROR ").append(e);
            }
            return sb.toString();
        }
    }

    public static void main(String[] a) throws Exception {
        int port = Integer.parseInt(a[0]);
        boolean empty = a[2].equals("empty");
        byte[] p1 = "A".repeat(Integer.parseInt(a[3])).getBytes(StandardCharsets.US_ASCII);
        byte[] p2 = "B".repeat(Integer.parseInt(a[4])).getBytes(StandardCharsets.US_ASCII);
        int runs = Integer.parseInt(a[5]);
        long delay = Long.parseLong(a[6]);
        Map<String, Integer> tally = new TreeMap<>();
        for (int i = 0; i < runs; i++) {
            log = a.length > 7 && i == 0;
            tally.merge(once(port, a[1], empty, p1, p2, delay).replaceAll(" thread=.*", ""), 1, Integer::sum);
        }
        System.out.println("CASE path=" + a[1] + " mode=" + a[2] + " sent=" + (p1.length + p2.length) + " bytes (" + p1.length
                + " x 'A'" + (empty ? " + empty DATA" : "") + " + " + p2.length + " x 'B') delayMs=" + delay + " runs=" + runs);
        tally.forEach((k, v) -> System.out.println("   " + v + "x  " + k));
    }
}
