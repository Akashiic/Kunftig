package com.akashic.kunftig.suggest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The command suggestions channel: what 1.13+ does with its Commands and Command Suggestions packets, as plugin
 * messages on {@link #CHANNEL}. No Minecraft classes.
 *
 * <pre>
 * client -> server
 *   LIST     (0): long hash                 the commands I may use, please; hash: the list I already have (0: none)
 *   ASK      (1): int id, UTF text          completions of the text up to the cursor, with its slash
 * server -> client
 *   COMMANDS (2): ubyte flags, long hash, ushort count, count x (UTF name, UTF usage)
 *                                           one part of the list; flags: {@link #FIRST}, {@link #LAST}
 *   SAME     (3):                           the list of that hash is still right
 *   ANSWER   (4): int id, int start, int end, ushort count, count x (UTF text, boolean, UTF tooltip when true)
 * </pre>
 *
 * A usage is what {@code ICommand#getCommandUsage} gives (a translation key or a text), empty when there is none to
 * trust (a plugin's command). The client speaks first, on join; a server that never answers has no Kunftig, and the
 * client completes with vanilla's packets. Unknown operations are ignored on both sides.
 */
public final class SuggestWire {

    public static final String CHANNEL = "kunftig:suggest";

    public static final byte LIST = 0;
    public static final byte ASK = 1;
    public static final byte COMMANDS = 2;
    public static final byte SAME = 3;
    public static final byte ANSWER = 4;

    public static final int FIRST = 1;
    public static final int LAST = 2;

    /** Longest text a client may ask about (1.7.10's chat holds 100 characters; other screens may hold more). */
    public static final int MAX_TEXT = 1024;
    /** As 1.13+'s server: at most this many suggestions go to a client. */
    public static final int MAX_SUGGESTIONS = 1000;
    /** Messages are kept under the 32 KiB that old proxies and Bukkit accept. */
    static final int MAX_BYTES = 30000;
    private static final int MAX_STRING = 512;

    private SuggestWire() {}

    /** One suggestion of an ANSWER; {@code tooltip} may be null. */
    public static final class Entry {

        public final String text;
        public final String tooltip;

        public Entry(String text, String tooltip) {
            this.text = text;
            this.tooltip = tooltip;
        }
    }

    public static final class Ask {

        public final int id;
        public final String text;

        Ask(int id, String text) {
            this.id = id;
            this.text = text;
        }
    }

    public static final class Answer {

        public final int id;
        /** The part of the asked text that a suggestion replaces. */
        public final int start;
        public final int end;
        public final List<Entry> entries;

        Answer(int id, int start, int end, List<Entry> entries) {
            this.id = id;
            this.start = start;
            this.end = end;
            this.entries = entries;
        }
    }

    public static final class Commands {

        public final int flags;
        public final long hash;
        public final Map<String, String> usages;

        Commands(int flags, long hash, Map<String, String> usages) {
            this.flags = flags;
            this.hash = hash;
            this.usages = usages;
        }
    }

    private interface Body {

        void write(DataOutputStream out) throws IOException;
    }

    private static byte[] message(int op, Body body) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(op);
            body.write(out);
        } catch (IOException e) {
            throw new IllegalStateException(e); // a byte array never fails
        }
        return bytes.toByteArray();
    }

    public static byte[] list(long hash) {
        return message(LIST, out -> out.writeLong(hash));
    }

    public static byte[] ask(int id, String text) {
        return message(ASK, out -> {
            out.writeInt(id);
            out.writeUTF(text);
        });
    }

    public static byte[] same() {
        return message(SAME, out -> {});
    }

    /** The operation of a message, or -1. */
    public static int op(byte[] data) {
        return data == null || data.length == 0 ? -1 : data[0];
    }

    /** The hash of a list of commands; never 0. */
    public static long hash(Map<String, String> usages) {
        long h = 1125899906842597L;
        for (Map.Entry<String, String> e : usages.entrySet()) {
            h = mix(mix(h, e.getKey()), e.getValue());
        }
        return h == 0 ? 1 : h;
    }

    private static long mix(long h, String s) {
        for (int i = 0; i < s.length(); i++) {
            h = 31 * h + s.charAt(i);
        }
        return 31 * h + 0x10001;
    }

    /** The list of commands (name to usage, "" for none) in as many messages as it takes. */
    public static List<byte[]> commands(Map<String, String> usages) {
        long hash = hash(usages);
        List<Map<String, String>> parts = new ArrayList<>();
        Map<String, String> part = new LinkedHashMap<>();
        int size = 0;
        for (Map.Entry<String, String> e : usages.entrySet()) {
            if (e.getKey()
                .length() > MAX_STRING) {
                continue;
            }
            String usage = e.getValue()
                .length() > MAX_STRING ? "" : e.getValue();
            int bytes = bytes(e.getKey()) + bytes(usage);
            if (size + bytes > MAX_BYTES) {
                parts.add(part);
                part = new LinkedHashMap<>();
                size = 0;
            }
            part.put(e.getKey(), usage);
            size += bytes;
        }
        parts.add(part);
        List<byte[]> out = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            int flags = (i == 0 ? FIRST : 0) | (i == parts.size() - 1 ? LAST : 0);
            Map<String, String> p = parts.get(i);
            out.add(message(COMMANDS, o -> {
                o.writeByte(flags);
                o.writeLong(hash);
                o.writeShort(p.size());
                for (Map.Entry<String, String> e : p.entrySet()) {
                    o.writeUTF(e.getKey());
                    o.writeUTF(e.getValue());
                }
            }));
        }
        return out;
    }

    /** The answer to an ASK: at most {@link #MAX_SUGGESTIONS} entries, and no more than fit in one message. */
    public static byte[] answer(int id, int start, int end, List<Entry> entries) {
        List<Entry> fit = new ArrayList<>();
        int size = 0;
        for (Entry e : entries) {
            if (e.text.length() > MAX_STRING) {
                continue;
            }
            size += bytes(e.text) + 1 + (e.tooltip == null ? 0 : bytes(e.tooltip));
            if (fit.size() == MAX_SUGGESTIONS || size > MAX_BYTES) {
                break;
            }
            fit.add(e);
        }
        return message(ANSWER, out -> {
            out.writeInt(id);
            out.writeInt(start);
            out.writeInt(end);
            out.writeShort(fit.size());
            for (Entry e : fit) {
                out.writeUTF(e.text);
                out.writeBoolean(e.tooltip != null);
                if (e.tooltip != null) {
                    out.writeUTF(e.tooltip);
                }
            }
        });
    }

    /** At most what {@code writeUTF} takes. */
    private static int bytes(String s) {
        return 2 + 3 * s.length();
    }

    private interface Reader<T> {

        T read(DataInputStream in) throws IOException;
    }

    private static <T> T read(byte[] data, int op, Reader<T> reader) {
        if (op(data) != op) {
            return null;
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 1, data.length - 1))) {
            return reader.read(in);
        } catch (IOException e) {
            return null; // malformed: ignored, like an unknown operation
        }
    }

    /** The hash of a LIST, or null when malformed. */
    public static Long readList(byte[] data) {
        return read(data, LIST, DataInputStream::readLong);
    }

    public static Ask readAsk(byte[] data) {
        return read(data, ASK, in -> {
            int id = in.readInt();
            String text = in.readUTF();
            return text.length() > MAX_TEXT ? null : new Ask(id, text);
        });
    }

    public static Commands readCommands(byte[] data) {
        return read(data, COMMANDS, in -> {
            int flags = in.readUnsignedByte();
            long hash = in.readLong();
            int n = in.readUnsignedShort();
            Map<String, String> usages = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) {
                String name = in.readUTF();
                usages.put(name, in.readUTF());
            }
            return new Commands(flags, hash, usages);
        });
    }

    public static Answer readAnswer(byte[] data) {
        return read(data, ANSWER, in -> {
            int id = in.readInt();
            int start = in.readInt();
            int end = in.readInt();
            int n = in.readUnsignedShort();
            if (start < 0 || end < start) {
                return null;
            }
            List<Entry> entries = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String text = in.readUTF();
                entries.add(new Entry(text, in.readBoolean() ? in.readUTF() : null));
            }
            return new Answer(id, start, end, Collections.unmodifiableList(entries));
        });
    }
}
