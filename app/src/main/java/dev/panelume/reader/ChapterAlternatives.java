package dev.panelume.reader;

import android.net.Uri;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Search suggestions, not identity merges. The user must explicitly choose a release. */
final class ChapterAlternatives {
    private ChapterAlternatives() {}
    private static final Pattern EPISODE_LABEL=Pattern.compile(
        "(?i)^(?:episode|ep\\.?)\\s+(\\d{1,7}(?:\\.\\d{1,4})?)(?=$|\\s|[-:])");

    static final class Match {
        final CatalogSource.Title title;
        final CatalogSource.Episode episode; // null: matching title only, not a confirmed chapter
        Match(CatalogSource.Title title,CatalogSource.Episode episode) {
            this.title=title;this.episode=episode;
        }
    }

    static String number(String provider,CatalogSource.Episode episode) {
        String raw=episode.number;
        // WEBTOON's episode_no is an internal sequence, not always the visible chapter.
        if("webtoon".equals(provider)) {
            Matcher m=EPISODE_LABEL.matcher(episode.name.trim());
            if(!m.find()) return "";
            raw=m.group(1);
        }
        try {return Names.normalizeNumber(raw);}
        catch(IllegalArgumentException invalid) {return "";}
    }

    static boolean sameTitle(String a,String b) {
        String key=Names.key(a);
        return !key.isEmpty() && key.equals(Names.key(b));
    }

    static List<CatalogSource> sources(String current) {
        return sources(current,CatalogSource.SOURCES);
    }

    static List<CatalogSource> sources(String current,List<CatalogSource> enabled) {
        List<CatalogSource> sources=new ArrayList<>();
        java.util.Set<String> ids=new java.util.HashSet<>();
        for(CatalogSource source:enabled) ids.add(source.id());
        for(String id:new String[]{"webtoon","mangadex","atsumaru","weebcentral","mangaread","mangakatana","mangaball"}) {
            CatalogSource source=CatalogSource.named(id);
            if(source!=null && !current.equals(id) && ids.contains(id)) sources.add(source);
        }
        return sources;
    }

    static List<Match> find(CatalogSource source,String title,String chapter) throws IOException {
        List<Match> matches=new ArrayList<>();
        if(title.trim().isEmpty()) return matches;
        int inspected=0;
        java.util.Set<String> seen=new java.util.HashSet<>();
        for(CatalogSource.Title candidate:source.search(title)) {
            if(Thread.currentThread().isInterrupted()) throw new IOException("cancelled");
            if(!source.id().equals(candidate.provider) || !sameTitle(title,candidate.name)
                || !seen.add(candidate.key())) continue;
            // Do not open an unvalidated title URL from a search result.
            try {CatalogHttp.check(candidate.url,source::accepts);}
            catch(IOException rejected) {continue;}
            if(++inspected>2) break;
            int before=matches.size();
            if(!chapter.isEmpty()) {
                try {
                    for(CatalogSource.Episode row:source.episodes(candidate)) {
                        for(CatalogSource.Episode release:row.releases()) {
                            if(!chapter.equals(number(source.id(),release))) continue;
                            try {CatalogHttp.check(release.url,source::accepts);}
                            catch(IOException rejected) {continue;}
                            matches.add(new Match(candidate,release));
                            if(matches.size()>=6) return matches;
                        }
                    }
                } catch(IOException | RuntimeException unavailable) {
                    if(Thread.currentThread().isInterrupted()) throw new IOException("cancelled");
                    // Title discovery is still useful; don't claim chapter availability.
                }
            }
            if(matches.size()==before) matches.add(new Match(candidate,null));
        }
        return matches;
    }

    // Verified official publisher domains. These are browser search shortcuts, not
    // native download adapters or claims that a given chapter is available there.
    static final String[] PUBLISHER_NAMES={"Tapas","Tappytoon","Manta","Lezhin Comics"};
    private static final String[] PUBLISHER_DOMAINS={"tapas.io","tappytoon.com","manta.net","lezhinus.com"};

    static String publisherSearch(int index,String title) {
        return "https://www.google.com/search?q="+Uri.encode("site:"+PUBLISHER_DOMAINS[index]+" \""+title+"\"");
    }

    // Independently verified public episode page; the numeric ID differs from
    // the displayed episode number. Browser only, so official access rules apply.
    static String officialChapter(String title,String chapter,String currentProvider) {
        if(!"webtoon".equals(currentProvider) && sameTitle(title,"My Life as a Loser 2") && "3".equals(chapter))
            return "https://www.webtoons.com/en/drama/my-life-as-a-loser-2/episode-3/viewer?episode_no=4&title_no=6414";
        return "";
    }
}
