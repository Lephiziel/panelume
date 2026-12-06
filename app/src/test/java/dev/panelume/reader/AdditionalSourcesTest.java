package dev.panelume.reader;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public final class AdditionalSourcesTest {
    @Test public void katanaFindsSeriesAndExactChapters() throws Exception {
        MangaKatanaSource source=new MangaKatanaSource(new CatalogHttp());
        List<CatalogSource.Title> titles=source.searchResults("<div id='book_list'><div class='item'>"
            +"<img src='https://mangakatana.com/cover.jpg'><h3><a href='/manga/fixture.42'>Fixture</a></h3></div>"
            +"<h3><a href='https://evil.invalid/manga/evil.43'>Other</a></h3></div>");
        assertEquals(1,titles.size());
        assertEquals("fixture.42",titles.get(0).id);
        List<CatalogSource.Episode> chapters=source.chapterList("<a href='/manga/fixture.42/c3.5'>3.5</a>"
            +"<a href='/manga/other.12/c1'>Wrong series</a><a href='/manga/fixture.42/c1'>1</a>"
            +"<a href='/manga/fixture.42/c1'>Duplicate</a>","fixture.42");
        assertEquals(2,chapters.size());
        assertEquals("fixture.42/c1",chapters.get(0).id);
        assertEquals("3.5",chapters.get(1).number);
        assertEquals(Arrays.asList("https://i.mangakatana.com/a.jpg","https://i.mangakatana.com/b.jpg"),
            source.pageLinks("<script>var images=['https://i.mangakatana.com/a.jpg','https://i.mangakatana.com/b.jpg'];set('data-src', images);</script>"));
        rejects(()->source.pageLinks("<script>var images=['https://evil.invalid/a.jpg'];set('data-src',images);</script>"));
        rejects(()->source.pageLinks("<script>var images=['https://i.mangakatana.com/a.jpg',makeUrl()];set('data-src',images);</script>"));
        rejects(()->source.pageLinks("<html>Sign in</html>"));
    }

    @Test public void mangaBallSearchChaptersAndReaderUseExactIds() throws Exception {
        CatalogHttp fixture=new CatalogHttp(){
            @Override String text(String address,String accept,Predicate<String> allowed)throws IOException{
                CatalogHttp.check(address,allowed);
                if(address.contains("/title/search-advanced")){
                    assertTrue(address.contains("chapterLanguage=en"));
                    assertTrue(address.contains("adult_mode=no_18"));
                    return "{\"data\":[{\"id\":\"title1\",\"name\":\"Fixture\",\"image\":{\"cover\":{\"path\":\"title1/cover.jpg\"}}}]}";
                }
                assertTrue(address.endsWith("chapter_id=release2"));
                return "{\"data\":{\"chapter\":{\"pages\":[\"https://gengar.poke-black-and-white.net/storage/1.jpg\",\"https://totodile.red-and-blue.net/storage/2.webp\"]}}}";
            }
            @Override String postJson(String address,String body,Predicate<String> allowed)throws IOException{
                CatalogHttp.check(address,allowed);
                assertTrue(address.endsWith("/chapter/chapter-listing-by-title-id"));
                assertEquals("{\"title_id\":\"title1\"}",body);
                return "{\"data\":[{\"id\":\"release1\",\"lang\":\"en\",\"number\":3,\"group\":{\"name\":\"Team A\"}},"
                    +"{\"id\":\"release2\",\"lang\":\"en\",\"number\":\"3.0\",\"group\":{\"name\":\"Team B\"}},"
                    +"{\"id\":\"release3\",\"lang\":\"ru\",\"number\":3},{\"id\":\"next\",\"lang\":\"en\",\"number\":4}]}";
            }
        };
        MangaBallSource source=new MangaBallSource(fixture);
        CatalogSource.Title title=source.search("Fixture").get(0);
        List<CatalogSource.Episode> chapters=source.episodes(title,Collections.singletonList("release2"));
        assertEquals(2,chapters.size());
        assertEquals("release2",chapters.get(0).id);
        assertEquals(2,chapters.get(0).releases().size());
        assertEquals("Team B",chapters.get(0).credit);
        assertEquals(2,source.pages(chapters.get(0)).size());
        rejects(()->source.pageLinks("{\"data\":{\"chapter\":{\"pages\":[\"https://evil.invalid/a.jpg\"]}}}"));
        rejects(()->source.pageLinks("{\"data\":{\"chapter\":{\"pages\":[null]}}}"));
        assertNotNull(CatalogSource.named("mangakatana"));
        assertNotNull(CatalogSource.named("mangaball"));
    }
    private interface Checked{void run()throws Exception;}
    private static void rejects(Checked op)throws Exception{
        try{op.run();fail("Expected refusal");}catch(IOException expected){}
    }
}
