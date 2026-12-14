package il.co.londkirs.turbo;

import java.io.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import static il.co.londkirs.turbo.Fileset.*;

public class FileTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private File file(String name, int value) throws IOException {
        File f = new File(folder.getRoot(),name);
        try (OutputStream out = new FileOutputStream(f)) { out.write(value); }
        return f;
    }
    private Entry pair() throws IOException {
        Entry candidate = new Entry(file("copy",1));
        candidate.keeper = new Entry(file("original",1));
        return candidate;
    }
    @Test public void matchingPair() throws Exception {
        assertTrue(unchanged(pair()));
    }
    @Test public void missingOriginal() throws Exception {
        Entry candidate = pair();
        assertTrue(candidate.keeper.f.delete());
        assertFalse(unchanged(candidate));
    }
    @Test public void sameLengthAndTimeDifferentBytes() throws Exception {
        Entry candidate = pair();
        File original = file("original",2);
        assertTrue(original.setLastModified(candidate.keeper.time));
        assertFalse(unchanged(candidate));
    }
    @Test public void noLongerEmpty() throws Exception {
        File dir = folder.newFolder();
        Entry e = new Entry(dir);
        assertTrue(new File(dir,"keep").createNewFile());
        assertFalse(unchanged(e));
    }
    @Test public void categories() throws Exception {
        assertEquals(0,kind(file("test.APK",1)));
        assertEquals(5,kind(file("Screenshot_1.webp",1)));
        assertEquals(8,kind(file("update.apk.part",1)));
        assertEquals(1,kind(file("movie.mkv",1)));
    }
    @Test public void memoryMetrics() {
        assertEquals(75,Core.percent(1024,4096));
        assertEquals("1.0 GB",Core.size(1073741824L));
    }
}
