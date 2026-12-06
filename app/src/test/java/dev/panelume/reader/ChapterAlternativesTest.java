package dev.panelume.reader;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public final class ChapterAlternativesTest {
    private static CatalogSource.Episode ep(String id,String number,String label) {
        return new CatalogSource.Episode(id,number,label,"https://www.webtoons.com/en/fixture/viewer","",false);
    }
    @Test public void visibleWebtoonNumberIsNotInternalId() {
        assertEquals("3",ChapterAlternatives.number("webtoon",ep("4","4","Episode 3")));
        assertEquals("",ChapterAlternatives.number("webtoon",ep("3","3","A new beginning")));
        assertEquals("0",ChapterAlternatives.number("webtoon",ep("1","1","Episode 0 (Premiere)")));
        assertEquals("3.5",ChapterAlternatives.number("atsumaru",ep("a","3.50","Other")));
        assertFalse(ChapterAlternatives.sameTitle("My Life as a Loser","My Life as a Loser 2"));
        assertTrue(ChapterAlternatives.officialChapter("My Life as a Loser 2","3","atsumaru").contains("episode_no=4"));
        assertEquals("",ChapterAlternatives.officialChapter("My Life as a Loser","3","atsumaru"));
        assertEquals("",ChapterAlternatives.officialChapter("My Life as a Loser 2","3","webtoon"));
        assertEquals("webtoon/6414",new WebtoonSource(new CatalogHttp()).knownTitle("My Life as a Loser 2").id);
        assertEquals("webtoon/3114",new WebtoonSource(new CatalogHttp()).knownTitle("My Life as a Loser").id);
    }

    @Test public void exactTitleAndVisibleChapterAreRequired() throws Exception {
        CatalogSource.Title exact=new CatalogSource.Title("webtoon","2","My Life as a Loser 2","https://www.webtoons.com/en/fixture/list","","");
        CatalogSource.Title original=new CatalogSource.Title("webtoon","1","My Life as a Loser","https://www.webtoons.com/en/original/list","","");
        CatalogSource source=new CatalogSource() {
            public String id(){return "webtoon";}
            public String name(){return "WEBTOON";}
            public boolean accepts(String host){return host.equals("www.webtoons.com");}
            public boolean imageHost(String host){return false;}
            public List<Title> search(String q){return Arrays.asList(original,exact);}
            public List<Episode> episodes(Title t){
                assertSame(exact,t);
                return Arrays.asList(ep("3","3","Episode 2"),ep("4","4","Episode 3"));
            }
            public List<String> pages(Episode e){throw new AssertionError("Search must not download");}
        };
        List<ChapterAlternatives.Match> matches=ChapterAlternatives.find(source,exact.name,"3");
        assertEquals(1,matches.size());
        assertSame(exact,matches.get(0).title);
        assertEquals("4",matches.get(0).episode.id);
        matches=ChapterAlternatives.find(source,exact.name,"99");
        assertEquals(1,matches.size());
        assertNull(matches.get(0).episode);
        assertFalse(ChapterAlternatives.sources("atsumaru").stream().anyMatch(s->s.id().equals("atsumaru")));
        assertTrue(ChapterAlternatives.publisherSearch(0,exact.name).contains("tapas.io"));
        assertTrue(ChapterAlternatives.sources("atsumaru").stream().anyMatch(s->s.id().equals("mangakatana")));
        assertTrue(ChapterAlternatives.sources("atsumaru").stream().anyMatch(s->s.id().equals("mangaball")));
        assertFalse(ChapterAlternatives.sources("mangaball").stream().anyMatch(s->s.id().equals("mangaball")));
    }
}
