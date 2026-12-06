package dev.panelume.reader;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public final class ChapterAlternativesTest {
    private static CatalogSource.Episode ep(String id,String number,String label,boolean external) {
        return new CatalogSource.Episode(id,number,label,"https://www.webtoons.com/","",external);
    }
    @Test public void visibleWebtoonNumberIsNotInternalId() {
        assertEquals("3",ChapterAlternatives.chapterNumber("webtoon",ep("4","4","Episode 3",false)));
        assertEquals("0",ChapterAlternatives.chapterNumber("webtoon",ep("1","1","Episode 0 (Premiere)",false)));
        assertEquals("",ChapterAlternatives.chapterNumber("webtoon",ep("3","3","Prologue",false)));
        assertEquals("3.5",ChapterAlternatives.chapterNumber("atsumaru",ep("a","3.50","Other",false)));
        assertFalse(ChapterAlternatives.sameTitle("My Life as a Loser 2","My Life as a Loser"));
        assertTrue(ChapterAlternatives.sameTitle("My Life as a Loser 2","MY LIFE AS A LOSER 2"));
        assertTrue(ChapterAlternatives.sameTitle("Viral Hit","How to Fight"));
    }

    @Test public void lookupMatchesOnlyTitleAndVisibleNumber() throws Exception {
        CatalogSource.Title original=new CatalogSource.Title("atsumaru","old","My Life as a Loser 2","","","");
        CatalogSource.Title correct=new CatalogSource.Title("webtoon","webtoon/6414",original.name,"","","");
        CatalogSource.Title wrong=new CatalogSource.Title("webtoon","webtoon/3114","My Life as a Loser","","","");
        CatalogSource source=new WebtoonStub(correct,wrong);
        List<ChapterAlternatives.Match> hits=ChapterAlternatives.matches(source,original,"3");
        assertEquals(1,hits.size());
        assertEquals("webtoon/6414",hits.get(0).title.id);
        assertEquals("4",hits.get(0).episode.id);
        assertTrue(hits.get(0).episode.external);
        assertTrue(ChapterAlternatives.matches(source,original,"").isEmpty());
    }
    @Test public void officialDestinationsAreNotNativeSources() {
        assertTrue(OfficialCatalogs.destinations("A & B")[0].contains("A%20%26%20B"));
        assertTrue(OfficialCatalogs.knownEpisode("My Life as a Loser 2","3").contains("episode_no=4"));
        assertEquals("",OfficialCatalogs.knownEpisode("My Life as a Loser","3"));
        assertNull(CatalogSource.named("manta"));
        assertEquals("webtoon/6414",new WebtoonSource(new CatalogHttp()).knownTitle("My Life as a Loser 2").id);
    }

    private static final class WebtoonStub implements CatalogSource {
        final Title correct,wrong;
        WebtoonStub(Title correct,Title wrong){this.correct=correct;this.wrong=wrong;}
        public String id(){return "webtoon";}
        public String name(){return "WEBTOON";}
        public List<Title> search(String q){return Arrays.asList(wrong,correct);}
        public List<Episode> episodes(Title title) {
            assertEquals(correct.id,title.id);
            return Arrays.asList(ep("3","3","Episode 2",false),ep("4","4","Episode 3",true));
        }
        public List<String> pages(Episode e){throw new AssertionError("Discovery must not fetch images");}
        public boolean accepts(String h){return true;}
        public boolean imageHost(String h){return false;}
    }
}
