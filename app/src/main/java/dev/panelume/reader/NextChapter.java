package dev.panelume.reader;
import java.util.List;

/** Catalogue order is authoritative; never invent or skip a successor. */
final class NextChapter {
    static final int THRESHOLD=75;
    private NextChapter() {}
    static boolean canPrepare(int percent,boolean eligible,boolean enabled,boolean networkAllowed) {
        return percent>=THRESHOLD && eligible && enabled && networkAllowed;
    }
    // Prefetch is opt-in and not evidence of reading completion. Use the visible
    // scroll position, not page-count frontier (pages may have very different heights).
    static boolean readyToPrepare(int percent,boolean anyRendered) {
        return anyRendered && percent>=THRESHOLD;
    }
    // Resolve navigation at the visible end even before completion is recorded.
    // Download permission remains a separate opt-in gate.
    static boolean wantsLookup(boolean preparation,boolean atEnd,boolean rendered) {
        return preparation || (atEnd && rendered);
    }
    static boolean sameNumber(String a,String b) {
        if(a.isEmpty()||b.isEmpty()) return false;
        try {return new java.math.BigDecimal(a).compareTo(new java.math.BigDecimal(b))==0;}
        catch(NumberFormatException invalid) {return false;}
    }
    static Successor after(List<CatalogSource.Episode> feed,String current) {
        if (current==null || current.isEmpty()) return null;
        int found=-1;
        for (int i=0;i<feed.size();i++) {
            if (feed.get(i).release(current)!=null) {
                if (found>=0) return null;
                found=i;
            }
        }
        if (found<0) return null;
        if (found+1==feed.size()) return new Successor(null);
        CatalogSource.Episode next=feed.get(found+1);
        if (next.id.isEmpty()) return null;
        int matches=0;
        for (CatalogSource.Episode episode:feed) if (episode.release(next.id)!=null) matches++;
        return matches==1?new Successor(next):null;
    }
    static final class Successor {
        final CatalogSource.Episode episode;
        Successor(CatalogSource.Episode episode) { this.episode=episode; }
    }
}
