package dev.panelume.reader;

import android.content.Context;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public final class DiscoverySourcesTest {
    private static Context fresh() {
        Context c=RuntimeEnvironment.getApplication();
        c.getSharedPreferences("panelume_preferences",Context.MODE_PRIVATE).edit().clear().commit();
        return c;
    }

    private static Set<String> ids(List<CatalogSource> sources) {
        return sources.stream().map(CatalogSource::id).collect(Collectors.toSet());
    }

    @Test public void allEnabledByDefaultAndPreferencePersists() {
        Context c=fresh();
        assertEquals(ids(CatalogSource.SOURCES),ids(Prefs.discoverySources(c)));
        Set<String> wanted=new HashSet<>(Arrays.asList("atsumaru","mangadex"));
        assertTrue(Prefs.discoverySources(c,wanted));
        wanted.clear();
        assertEquals(new HashSet<>(Arrays.asList("atsumaru","mangadex")),ids(Prefs.discoverySources(c)));
        assertNotNull(CatalogSource.named("mangaball"));
        assertEquals(Collections.singleton("mangadex"),
            ids(ChapterAlternatives.sources("atsumaru",Prefs.discoverySources(c))));
        assertTrue(Prefs.discoverySources(c,ids(CatalogSource.SOURCES)));
        assertEquals(ids(CatalogSource.SOURCES),ids(Prefs.discoverySources(c)));
    }

    @Test public void cannotSaveEmptyOrUnknownOnlySelection() {
        Context c=fresh();
        assertTrue(Prefs.discoverySources(c,Collections.singleton("atsumaru")));
        assertFalse(Prefs.discoverySources(c,Collections.emptySet()));
        assertFalse(Prefs.discoverySources(c,Collections.singleton("not-a-provider")));
        assertEquals(Collections.singleton("atsumaru"),ids(Prefs.discoverySources(c)));
        assertTrue(ChapterAlternatives.sources("atsumaru",Prefs.discoverySources(c)).isEmpty());
    }

    @Test public void obsoleteDisabledIdsDoNotDisableNewProviders() {
        Context c=fresh();
        c.getSharedPreferences("panelume_preferences",Context.MODE_PRIVATE).edit()
            .putStringSet("discovery_disabled_sources",new HashSet<>(Arrays.asList("retired","mangadex"))).commit();
        Set<String> enabled=ids(Prefs.discoverySources(c));
        assertTrue(enabled.contains("mangaball"));
        assertFalse(enabled.contains("mangadex"));
        assertEquals(CatalogSource.SOURCES.size()-1,enabled.size());
        c.getSharedPreferences("panelume_preferences",Context.MODE_PRIVATE).edit()
            .putStringSet("discovery_disabled_sources",ids(CatalogSource.SOURCES)).commit();
        assertEquals(ids(CatalogSource.SOURCES),ids(Prefs.discoverySources(c)));
    }
}
