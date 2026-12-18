package app.bale;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bale — make a ZIP out of files on the phone, or unpack one into a folder.
 *
 * Everything happens on the device: files are read through the system pickers,
 * zipped or unzipped in memory, and written only where the user points.
 * No INTERNET permission, no analytics, no third-party libraries.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_PICK_FILES = 4001;
    private static final int REQUEST_SAVE_ZIP = 4002;
    private static final int REQUEST_PICK_ZIP = 4003;
    private static final int REQUEST_PICK_FOLDER = 4004;
    private static final long MAX_INPUT_BYTES = 80L * 1024 * 1024;
    private static final long MAX_OUTPUT_BYTES = 200L * 1024 * 1024;

    private TextView statusView;
    private TextView detailView;
    private TextView entriesView;

    private List<String> pendingNames = new ArrayList<>();
    private List<byte[]> pendingContents = new ArrayList<>();
    private byte[] pendingArchive;
    private List<ZipKit.Entry> pendingEntries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFBFAF7);
        root.setPadding(dp(16), dp(18), dp(16), dp(14));

        TextView title = new TextView(this);
        title.setText("Bale");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF16202A);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Zip files on this phone, or unpack one. Nothing is uploaded.");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF6B6F76);
        root.addView(subtitle);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(12), 0, 0);
        buttons.addView(button("Create ZIP", new View.OnClickListener() {
            @Override public void onClick(View v) { pickFiles(); }
        }));
        buttons.addView(button("Extract ZIP", new View.OnClickListener() {
            @Override public void onClick(View v) { pickZip(); }
        }));
        root.addView(buttons);

        statusView = new TextView(this);
        statusView.setText("Pick a starting point above.");
        statusView.setTextSize(13);
        statusView.setTextColor(0xFF16202A);
        statusView.setPadding(0, dp(12), 0, 0);
        root.addView(statusView);

        detailView = new TextView(this);
        detailView.setTextSize(12);
        detailView.setTextColor(0xFF6B6F76);
        detailView.setPadding(0, dp(4), 0, dp(10));
        root.addView(detailView);

        entriesView = new TextView(this);
        entriesView.setTextSize(12);
        entriesView.setTextColor(0xFF16202A);
        entriesView.setTypeface(Typeface.MONOSPACE);
        root.addView(entriesView);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFFBFAF7);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private Button button(String caption, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(caption);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.rightMargin = dp(8);
        button.setLayoutParams(params);
        return button;
    }

    private void pickFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(intent, REQUEST_PICK_FILES);
        } catch (Exception e) {
            toast("No file picker available");
        }
    }

    private void pickZip() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQUEST_PICK_ZIP);
        } catch (Exception e) {
            toast("No file picker available");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQUEST_PICK_FILES) {
            collectFiles(data);
        } else if (requestCode == REQUEST_SAVE_ZIP) {
            writeArchive(data.getData());
        } else if (requestCode == REQUEST_PICK_ZIP) {
            readArchive(data.getData());
        } else if (requestCode == REQUEST_PICK_FOLDER) {
            extractInto(data.getData());
        }
    }

    private void collectFiles(Intent data) {
        pendingNames.clear();
        pendingContents.clear();
        List<Uri> uris = new ArrayList<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) uris.add(clip.getItemAt(i).getUri());
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) {
            statusView.setText("Nothing was picked.");
            return;
        }

        long total = 0;
        for (Uri uri : uris) {
            try {
                byte[] bytes = readAll(uri, MAX_INPUT_BYTES - total);
                total += bytes.length;
                pendingNames.add(nameOf(uri));
                pendingContents.add(bytes);
            } catch (Exception e) {
                statusView.setText("Could not read " + nameOf(uri) + ". Nothing was zipped.");
                pendingNames.clear();
                pendingContents.clear();
                return;
            }
        }
        showSelection(pendingNames, total);
        requestSaveArchive();
    }

    private void requestSaveArchive() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "archive.zip");
        try {
            startActivityForResult(intent, REQUEST_SAVE_ZIP);
        } catch (Exception e) {
            toast("No save dialog available");
        }
    }

    private void writeArchive(Uri target) {
        if (target == null || pendingNames.isEmpty()) return;
        try {
            byte[] archive = ZipKit.create(pendingNames, pendingContents, 6);
            OutputStream stream = getContentResolver().openOutputStream(target);
            if (stream == null) throw new IllegalStateException("no stream");
            try {
                stream.write(archive);
            } finally {
                stream.close();
            }
            statusView.setText("Zipped " + pendingNames.size() + " file(s).");
            detailView.setText("Archive size " + ZipKit.humanSize(archive.length)
                    + " from " + ZipKit.humanSize(totalOf(pendingContents)) + " of input.");
            entriesView.setText(joinNames(pendingNames));
            pendingNames.clear();
            pendingContents.clear();
        } catch (Exception e) {
            statusView.setText("Zipping failed: " + e.getClass().getSimpleName());
        }
    }

    private void readArchive(Uri uri) {
        try {
            byte[] archive = readAll(uri, MAX_INPUT_BYTES);
            List<ZipKit.Entry> entries = ZipKit.list(archive);
            pendingArchive = archive;
            pendingEntries = entries;
            showEntries(nameOf(uri), entries);
            requestFolder();
        } catch (Exception e) {
            pendingArchive = null;
            pendingEntries = new ArrayList<>();
            statusView.setText("That file is not a readable ZIP archive.");
            detailView.setText("");
            entriesView.setText("");
        }
    }

    private void requestFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        try {
            startActivityForResult(intent, REQUEST_PICK_FOLDER);
        } catch (Exception e) {
            toast("No folder picker available");
        }
    }

    private void extractInto(Uri treeUri) {
        if (pendingArchive == null || treeUri == null) return;
        try {
            Map<String, byte[]> files = ZipKit.extract(pendingArchive);
            String rootId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri root = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId);
            Map<String, Uri> folders = new LinkedHashMap<>();
            folders.put("", root);
            long written = 0;
            int count = 0;
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
                String name = entry.getKey();
                byte[] bytes = entry.getValue();
                written += bytes.length;
                if (written > MAX_OUTPUT_BYTES) {
                    statusView.setText("Stopped after 200 MB. Extract the rest into another folder.");
                    break;
                }
                Uri parent = folderFor(name, folders, treeUri, root);
                String leaf = name.contains("/") ? name.substring(name.lastIndexOf('/') + 1) : name;
                Uri file = DocumentsContract.createDocument(getContentResolver(), parent,
                        "application/octet-stream", leaf);
                if (file == null) throw new IllegalStateException("could not create " + leaf);
                OutputStream stream = getContentResolver().openOutputStream(file);
                if (stream == null) throw new IllegalStateException("no stream for " + leaf);
                try {
                    stream.write(bytes);
                } finally {
                    stream.close();
                }
                count++;
            }
            statusView.setText("Extracted " + count + " file(s) into the folder you picked.");
            detailView.setText("Total written " + ZipKit.humanSize(written) + ".");
            pendingArchive = null;
            pendingEntries = new ArrayList<>();
        } catch (Exception e) {
            statusView.setText("Extracting failed: " + e.getClass().getSimpleName());
        }
    }

    private Uri folderFor(String path, Map<String, Uri> folders, Uri treeUri, Uri root) throws Exception {
        if (!path.contains("/")) return root;
        String[] parts = path.split("/");
        StringBuilder walked = new StringBuilder();
        Uri current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i].isEmpty()) continue;
            if (walked.length() > 0) walked.append('/');
            walked.append(parts[i]);
            String key = walked.toString();
            Uri known = folders.get(key);
            if (known == null) {
                known = DocumentsContract.createDocument(getContentResolver(), current,
                        DocumentsContract.Document.MIME_TYPE_DIR, parts[i]);
                if (known == null) throw new IllegalStateException("could not create folder " + parts[i]);
                folders.put(key, known);
            }
            current = known;
        }
        return current;
    }

    private String nameOf(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name != null && name.contains("/")) name = name.substring(name.lastIndexOf('/') + 1);
        if (name != null && name.contains(":")) name = name.substring(name.lastIndexOf(':') + 1);
        return name == null ? "file" : name;
    }

    private byte[] readAll(Uri uri, long limit) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) throw new IllegalStateException("no stream");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        long total = 0;
        try {
            while ((read = input.read(chunk)) > 0) {
                total += read;
                if (total > limit) throw new IllegalStateException("too large");
                buffer.write(chunk, 0, read);
            }
        } finally {
            input.close();
        }
        return buffer.toByteArray();
    }

    private long totalOf(List<byte[]> contents) {
        long total = 0;
        for (byte[] item : contents) total += item.length;
        return total;
    }

    private String joinNames(List<String> names) {
        StringBuilder builder = new StringBuilder();
        for (String name : names) {
            if (builder.length() > 0) builder.append('\n');
            builder.append(name);
        }
        return builder.toString();
    }

    /** Package-private so the Robolectric test can render real states. */
    void showSelection(List<String> names, long totalBytes) {
        statusView.setText("Picked " + names.size() + " file(s). Choose where to save the ZIP.");
        detailView.setText("Input size " + ZipKit.humanSize(totalBytes) + ".");
        entriesView.setText(joinNames(names));
    }

    /** Package-private so the Robolectric test can render real states. */
    void showEntries(String archiveName, List<ZipKit.Entry> entries) {
        statusView.setText(archiveName + "  \u00b7  " + entries.size() + " entries. Choose a folder to extract into.");
        long total = 0;
        int files = 0;
        StringBuilder builder = new StringBuilder();
        for (ZipKit.Entry entry : entries) {
            if (entry.directory) continue;
            files++;
            total += Math.max(0, entry.size);
            if (builder.length() > 0) builder.append('\n');
            builder.append(entry.name).append("  ").append(ZipKit.humanSize(Math.max(0, entry.size)));
        }
        detailView.setText(files + " file(s), " + ZipKit.humanSize(total) + " uncompressed.");
        entriesView.setText(builder.toString());
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
