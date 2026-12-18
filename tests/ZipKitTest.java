import app.bale.ZipKit;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Plain-JVM checks for archive building and unpacking. Run: java -cp out ZipKitTest */
public class ZipKitTest {
    private static int passed = 0, failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("ok   " + name); }
        else { failed++; System.out.println("FAIL " + name); }
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        List<String> names = Arrays.asList("notes.txt", "folder/data.csv", "empty.txt");
        List<byte[]> contents = Arrays.asList(bytes("hello"), bytes("a,b\n1,2\n"), new byte[0]);
        byte[] archive = ZipKit.create(names, contents, 6);

        List<ZipKit.Entry> entries = ZipKit.list(archive);
        check("lists every file", entries.size() == 3);
        check("keeps folder paths", entries.get(1).name.equals("folder/data.csv"));
        check("reports real sizes", entries.get(0).size == 5 && entries.get(1).size == 8);
        check("directory flag false for files", !entries.get(0).directory);

        Map<String, byte[]> files = ZipKit.extract(archive);
        check("extracts all files", files.size() == 3);
        check("content survives", new String(files.get("notes.txt"), StandardCharsets.UTF_8).equals("hello"));
        check("nested content survives", new String(files.get("folder/data.csv"), StandardCharsets.UTF_8).equals("a,b\n1,2\n"));
        check("empty file survives", files.get("empty.txt").length == 0);

        byte[] stored = ZipKit.create(names, contents, 0);
        check("store mode still round trips", ZipKit.extract(stored).size() == 3);
        check("deflate is smaller for repeated text", archive.length < ZipKit.create(Arrays.asList("big.txt"),
                Arrays.asList(bytes(repeat("abcdefgh", 500))), 0).length);

        List<String> dupNames = Arrays.asList("a.txt", "a.txt", "a.txt");
        List<byte[]> dupContents = Arrays.asList(bytes("1"), bytes("2"), bytes("3"));
        Map<String, byte[]> dup = ZipKit.extract(ZipKit.create(dupNames, dupContents, 6));
        check("duplicate names get suffixes", dup.size() == 3 && dup.containsKey("a.txt")
                && dup.containsKey("a-2.txt") && dup.containsKey("a-3.txt"));

        Map<String, byte[]> unicode = ZipKit.extract(ZipKit.create(
                Arrays.asList("تقرير.txt", "مجلد/ملف.txt"),
                Arrays.asList(bytes("x"), bytes("y")), 6));
        check("unicode names survive", unicode.containsKey("تقرير.txt") && unicode.containsKey("مجلد/ملف.txt"));

        check("zip slip is stripped", ZipKit.safeName("../../etc/passwd").equals("etc/passwd"));
        check("absolute path stripped", ZipKit.safeName("/system/x").equals("system/x"));
        check("backslashes normalised", ZipKit.safeName("..\\windows\\x.dll").equals("windows/x.dll"));
        check("drive letter stripped", ZipKit.safeName("C:/temp/x.txt").equals("temp/x.txt"));
        check("empty name becomes file", ZipKit.safeName("///").equals("file"));

        boolean threw = false;
        try { ZipKit.create(Arrays.asList("a"), new ArrayList<byte[]>(), 6); }
        catch (IllegalArgumentException e) { threw = true; }
        check("mismatched lists rejected", threw);

        boolean badZip = false;
        try { ZipKit.extract(bytes("this is not a zip file")); } catch (Exception e) { badZip = true; }
        check("garbage input rejected", badZip);

        check("human sizes", ZipKit.humanSize(512).equals("512 B")
                && ZipKit.humanSize(2048).equals("2.0 KB")
                && ZipKit.humanSize(3 * 1024 * 1024).equals("3.0 MB"));

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static String repeat(String value, int times) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < times; i++) builder.append(value);
        return builder.toString();
    }
}
