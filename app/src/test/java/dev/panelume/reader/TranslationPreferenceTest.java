package dev.panelume.reader;

import android.content.Context;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public final class TranslationPreferenceTest {
    private static CatalogSource.Episode release(String id,String number,String group) {
        return new CatalogSource.Episode(id,number,"Chapter "+number,"https://atsu.moe/",group,false,group);
    }

    @Test public void explicitIdentityAndMissingTeamFallbackArePreserved() {
        CatalogSource.Episode a=release("aa","1","g1"), b=release("bb","1","g2"),
            c=release("cc","2","g1"), d=release("dd","2","g2"), e=release("ee","3","g1");
        List<CatalogSource.Episode> original=Arrays.asList(a.withAlternatives(Arrays.asList(a,b)),
            c.withAlternatives(Arrays.asList(c,d)),e);
        List<CatalogSource.Episode> chosen=TranslationPreference.apply(original,"g2","aa");
        assertEquals("aa",chosen.get(0).id);
        assertEquals("dd",chosen.get(1).id);
        assertEquals("ee",chosen.get(2).id);
        assertEquals("dd",NextChapter.after(chosen,"aa").episode.id);
        assertEquals(2,chosen.get(1).releases().size());
        assertEquals("cc",original.get(1).id);
        assertEquals(2,TranslationPreference.teams(original).size());
        assertEquals("aa",TranslationPreference.apply(original,"missing","").get(0).id);
        assertEquals("bb",TranslationPreference.apply(original,"g2","").get(0).id);
    }

    @Test public void preferencePersistsPerTitleAndResetsIndependently() {
        Context c=RuntimeEnvironment.getApplication();
        CatalogSource.Title a=new CatalogSource.Title("atsumaru","aa","A","","","");
        CatalogSource.Title b=new CatalogSource.Title("atsumaru","bb","B","","","");
        CatalogSource.Title other=new CatalogSource.Title("other","aa","A","","","");
        c.getSharedPreferences("panelume_translation_teams",Context.MODE_PRIVATE).edit().clear().commit();
        assertEquals("",Prefs.translationTeam(c,a));
        Prefs.translationTeam(c,a,"g2");
        Prefs.translationTeam(c,b,"g1");
        assertEquals("g2",Prefs.translationTeam(c,a));
        assertEquals("g1",Prefs.translationTeam(c,b));
        assertEquals("",Prefs.translationTeam(c,other));
        Prefs.translationTeam(c,a,"");
        assertEquals("",Prefs.translationTeam(c,a));
        assertEquals("g1",Prefs.translationTeam(c,b));
    }
}
