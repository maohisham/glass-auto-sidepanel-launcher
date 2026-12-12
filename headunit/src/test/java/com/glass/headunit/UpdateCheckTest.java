package com.glass.headunit;

import static org.junit.Assert.*;

import org.junit.Test;

public class UpdateCheckTest {

    private static final String RELEASE = "{\"tag_name\":\"v0.10.4\",\"draft\":false,\"prerelease\":false,\"assets\":["
            + "{\"name\":\"notes.txt\",\"browser_download_url\":\"https://example.com/notes.txt\",\"size\":10},"
            + "{\"name\":\"GlassSidePanel-0.10.4-headunit.apk\",\"size\":3882566,"
            + "\"digest\":\"sha256:7FEB64BE6E349DE2331CEA57548402AEF3FE57F9D704B540B376769124574526\","
            + "\"browser_download_url\":\"https://github.com/o/r/releases/download/v0.10.4/GlassSidePanel-0.10.4-headunit.apk\"}]}";

    @Test public void readsTheApk() {
        UpdateCheck.Release r = UpdateCheck.parse(RELEASE);
        assertNotNull(r);
        assertEquals("0.10.4", r.version);
        assertEquals("GlassSidePanel-0.10.4-headunit.apk", r.apkName);
        assertEquals(3882566L, r.size);
        assertEquals("7feb64be6e349de2331cea57548402aef3fe57f9d704b540b376769124574526", r.sha256);
        assertTrue(r.apkUrl.endsWith(".apk"));
    }

    @Test public void noDigestIsEmpty() {
        UpdateCheck.Release r = UpdateCheck.parse("{\"tag_name\":\"v1.0\",\"assets\":[{\"name\":\"a.apk\",\"browser_download_url\":\"https://x/a.apk\",\"size\":5}]}");
        assertNotNull(r);
        assertEquals("", r.sha256);
    }

    @Test public void skipsDraftsPreReleasesAndNoApk() {
        assertNull(UpdateCheck.parse(RELEASE.replace("\"draft\":false", "\"draft\":true")));
        assertNull(UpdateCheck.parse(RELEASE.replace("\"prerelease\":false", "\"prerelease\":true")));
        assertNull(UpdateCheck.parse("{\"tag_name\":\"v1.0\",\"assets\":[]}"));
        assertNull(UpdateCheck.parse("{\"tag_name\":\"v1.0\",\"assets\":[{\"name\":\"a.apk\",\"browser_download_url\":\"http://x/a.apk\"}]}"));
        assertNull(UpdateCheck.parse("{\"tag_name\":\"nightly\",\"assets\":[{\"name\":\"a.apk\",\"browser_download_url\":\"https://x/a.apk\"}]}"));
        assertNull(UpdateCheck.parse("not json"));
        assertNull(UpdateCheck.parse(null));
    }

    @Test public void comparesVersions() {
        assertTrue(UpdateCheck.newer("0.10.3-headunit", "v0.10.4"));
        assertTrue(UpdateCheck.newer("0.9.5-headunit", "v0.10.0"));
        assertTrue(UpdateCheck.newer("0.10.3-headunit", "v1.0"));
        assertTrue(UpdateCheck.newer("0.10", "0.10.1"));
        assertFalse(UpdateCheck.newer("0.10.3-headunit", "v0.10.3"));
        assertFalse(UpdateCheck.newer("0.10.3-headunit", "v0.10.2"));
        assertFalse(UpdateCheck.newer("0.10.0", "0.10"));
        assertFalse(UpdateCheck.newer("junk", "v0.10.4"));
        assertFalse(UpdateCheck.newer(null, "v0.10.4"));
    }

    @Test public void checksTwiceADay() {
        long h = 60L * 60 * 1000;
        assertTrue(UpdateCheck.due(0, 5 * h));
        assertFalse(UpdateCheck.due(10 * h, 21 * h));
        assertTrue(UpdateCheck.due(10 * h, 22 * h));
        assertTrue(UpdateCheck.due(10 * h, 9 * h));   // the clock went back
    }

    @Test public void notifiesOnceForANewVersion() {
        assertTrue(UpdateCheck.shouldNotify("0.10.3-headunit", "0.10.4", "", false));
        assertFalse(UpdateCheck.shouldNotify("0.10.3-headunit", "0.10.4", "0.10.4", false));   // already notified or dismissed
        assertTrue(UpdateCheck.shouldNotify("0.10.3-headunit", "0.10.5", "0.10.4", false));    // a newer one after that
    }

    @Test public void neverNotifiesDuringADrive() {
        assertFalse(UpdateCheck.shouldNotify("0.10.3", "0.10.4", "", true));
    }

    @Test public void noNoticeWhenNotNewer() {
        assertFalse(UpdateCheck.shouldNotify("0.10.4-headunit", "0.10.4", "", false));
        assertFalse(UpdateCheck.shouldNotify("0.10.4", "", "", false));
    }
}
