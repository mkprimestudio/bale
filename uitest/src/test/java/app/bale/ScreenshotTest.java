package app.bale;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.android.controller.ActivityController;

import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, manifest = Config.NONE, qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotTest {

    private MainActivity start() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class);
        MainActivity activity = controller.get();
        activity.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        controller.setup();
        return activity;
    }

    private Bitmap render(MainActivity activity, int width, int height, String path) throws Exception {
        View root = activity.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        root.draw(canvas);
        FileOutputStream out = new FileOutputStream(path);
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        return bitmap;
    }

    @Test
    public void emptyStateRenders() throws Exception {
        MainActivity activity = start();
        assertNotNull(activity);
        Bitmap bitmap = render(activity, 1080, 1920, "/tmp/bale-empty.png");
        assertEquals(1080, bitmap.getWidth());
        System.out.println("EMPTY_SCREENSHOT_WRITTEN");
    }

    @Test
    public void archiveStateRenders() throws Exception {
        MainActivity activity = start();
        byte[] archive = ZipKit.create(
                Arrays.asList("notes.txt", "photos/pier.jpg", "photos/harbour.jpg", "invoice-2026-03.pdf"),
                Arrays.asList(new byte[120], new byte[480_000], new byte[1_250_000], new byte[64_000]), 6);
        List<ZipKit.Entry> entries = ZipKit.list(archive);
        assertTrue(entries.size() == 4);
        activity.showEntries("backup.zip", entries);
        Bitmap bitmap = render(activity, 1080, 1920, "/tmp/bale-archive.png");
        assertEquals(1080, bitmap.getWidth());
        System.out.println("ARCHIVE_SCREENSHOT_WRITTEN");
    }
}
