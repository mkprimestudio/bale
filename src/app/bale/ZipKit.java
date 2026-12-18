package app.bale;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * ZIP building and unpacking as plain Java, so the part that decides whether
 * your archive is correct can be tested without a phone.
 */
public final class ZipKit {

    public static final class Entry {
        public final String name;
        public final long size;
        public final boolean directory;

        public Entry(String name, long size, boolean directory) {
            this.name = name;
            this.size = size;
            this.directory = directory;
        }
    }

    private ZipKit() {}

    /** Builds a deflated archive. Names are normalised so nothing escapes the archive root. */
    public static byte[] create(List<String> names, List<byte[]> contents, int level) throws IOException {
        if (names.size() != contents.size()) throw new IllegalArgumentException("names and contents differ in length");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            zip.setLevel(level);
            List<String> used = new ArrayList<>();
            for (int i = 0; i < names.size(); i++) {
                String name = uniqueName(safeName(names.get(i)), used);
                used.add(name);
                ZipEntry entry = new ZipEntry(name);
                zip.putNextEntry(entry);
                zip.write(contents.get(i));
                zip.closeEntry();
            }
        }
        return buffer.toByteArray();
    }

    private static void requireZip(byte[] archive) throws IOException {
        if (archive == null || archive.length < 4) throw new IOException("not a zip archive");
        if (archive[0] != 'P' || archive[1] != 'K') throw new IOException("not a zip archive");
    }

    /**
     * Lists entries from the central directory, which is the only place that
     * carries real sizes (the local headers a stream reads can say -1).
     */
    public static List<Entry> list(byte[] archive) throws IOException {
        requireZip(archive);
        int eocd = findEndOfCentralDirectory(archive);
        if (eocd < 0) throw new IOException("not a zip archive");
        int count = u16(archive, eocd + 10);
        long directoryOffset = u32(archive, eocd + 16);
        if (directoryOffset < 0 || directoryOffset >= archive.length) throw new IOException("bad central directory");

        List<Entry> entries = new ArrayList<>();
        int cursor = (int) directoryOffset;
        for (int i = 0; i < count; i++) {
            if (cursor + 46 > archive.length || u32(archive, cursor) != 0x02014b50L) {
                throw new IOException("bad central directory");
            }
            long uncompressed = u32(archive, cursor + 24);
            int nameLength = u16(archive, cursor + 28);
            int extraLength = u16(archive, cursor + 30);
            int commentLength = u16(archive, cursor + 32);
            if (cursor + 46 + nameLength > archive.length) throw new IOException("bad entry name");
            String name = new String(archive, cursor + 46, nameLength, java.nio.charset.StandardCharsets.UTF_8);
            entries.add(new Entry(name, uncompressed, name.endsWith("/")));
            cursor += 46 + nameLength + extraLength + commentLength;
        }
        return entries;
    }

    private static int findEndOfCentralDirectory(byte[] archive) {
        int lowest = Math.max(0, archive.length - 66560);
        for (int i = archive.length - 22; i >= lowest; i--) {
            if (u32(archive, i) == 0x06054b50L) return i;
        }
        return -1;
    }

    private static int u16(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
    }

    private static long u32(byte[] data, int offset) {
        return (data[offset] & 0xFFL) | ((data[offset + 1] & 0xFFL) << 8)
                | ((data[offset + 2] & 0xFFL) << 16) | ((data[offset + 3] & 0xFFL) << 24);
    }

    /** Unpacks files into memory, keyed by their safe name. Directories are skipped. */
    public static Map<String, byte[]> extract(byte[] archive) throws IOException {
        requireZip(archive);
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    int read;
                    while ((read = zip.read(buffer)) > 0) out.write(buffer, 0, read);
                    files.put(safeName(entry.getName()), out.toByteArray());
                }
                zip.closeEntry();
            }
        }
        return files;
    }

    /**
     * Strips absolute paths, drive letters and ".." so an archive can never
     * write outside the folder the user picked. This is the zip-slip guard.
     */
    public static String safeName(String raw) {
        String name = raw == null ? "file" : raw.replace('\\', '/');
        while (name.startsWith("/")) name = name.substring(1);
        if (name.length() > 1 && name.charAt(1) == ':') name = name.substring(2);
        List<String> parts = new ArrayList<>();
        for (String part : name.split("/")) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) continue;
            parts.add(part);
        }
        if (parts.isEmpty()) return "file";
        return String.join("/", parts);
    }

    private static String uniqueName(String name, List<String> used) {
        if (!used.contains(name)) return name;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String extension = dot > 0 ? name.substring(dot) : "";
        int counter = 2;
        String candidate = base + "-" + counter + extension;
        while (used.contains(candidate)) {
            counter++;
            candidate = base + "-" + counter + extension;
        }
        return candidate;
    }

    public static String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
