package dev.panelume.reader;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** User-confirmed cross-source discovery. Never aliases library IDs or changes another release. */
final class ChapterAlternatives {
    private static final Set<String> PROVIDERS=new HashSet<>(Arrays.asList(
        "webtoon","weebcentral","mangaread","mangadex","atsumaru"));
    private static final Pattern DISPLAY_NUMBER=Pattern.compile(
        "(?i)^\\s*(?:(?:episode|ep\\.?|chapter|ch\\.?)\\s*#?\\s*)?(\\d{1,7}(?:[.,]\\d{1,4})?)(?=\\s|[:.)–—-]|$)");
    private ChapterAlternatives() {}

    static String normalized(String number) {
        try {return Names.normalizeNumber(number);}
        catch(IllegalArgumentException invalid) {return "";}
    }

    static String chapterNumber(String provider,CatalogSource.Episode episode) {
        if(!"webtoon".equals(provider)) return normalized(episode.number);
        // WEBTOON's episodeNo is a stable ID, not necessarily the printed number.
        Matcher match=DISPLAY_NUMBER.matcher(episode.name);
        return match.find()?normalized(match.group(1)):"";
    }

    static boolean sameTitle(String original,String candidate) {
        String key=Names.key(candidate);
        if(key.isEmpty()) return false;
        if(key.equals(Names.key(original))) return true;
        for(String alias:Names.searchAliases(original)) if(key.equals(Names.key(alias))) return true;
        return false;
    }

    static final class Match {
        final CatalogSource.Title title;
        final CatalogSource.Episode episode;
        Match(CatalogSource.Title title,CatalogSource.Episode episode) {
            this.title=title;this.episode=episode;
        }
    }

    static List<Match> matches(CatalogSource source,CatalogSource.Title original,String number) throws IOException {
        if(number.isEmpty() || source.id().equals(original.provider)) return Collections.emptyList();
        List<CatalogSource.Title> hits=source.search(original.name);
        List<Match> found=new ArrayList<>();
        Set<String> titles=new LinkedHashSet<>();
        for(CatalogSource.Title hit:hits) {
            if(Thread.currentThread().isInterrupted()) break;
            if(!source.id().equals(hit.provider)||!sameTitle(original.name,hit.name)||!titles.add(hit.id)) continue;
            if(titles.size()>2) break;
            for(CatalogSource.Episode row:source.episodes(hit)) {
                if(Thread.currentThread().isInterrupted()) return found;
                for(CatalogSource.Episode release:row.releases()) {
                    if(number.equals(chapterNumber(hit.provider,release))) found.add(new Match(hit,release));
                    if(found.size()>=8) return found;
                }
            }
        }
        return found;
    }

    static Intent openIntent(Activity activity,Match match) {
        // Do not CLEAR_TOP: Back must return to the original failed chapter.
        return CatalogActivity.intent(activity,match.title)
            .putExtra("requested_episode",match.episode.id)
            .putExtra("requested_since",android.os.SystemClock.elapsedRealtime());
    }

    static void show(Activity activity,CatalogSource.Title original,CatalogSource.Episode episode) {
        String number=chapterNumber(original.provider,episode);
        new Search(activity,original,number).show();
    }

    private static final class Search {
        final Activity activity;
        final CatalogSource.Title original;
        final String number;
        final Handler main=new Handler(Looper.getMainLooper());
        final ExecutorService worker=Executors.newFixedThreadPool(4);
        final List<Match> found=new ArrayList<>();
        final List<String> labels=new ArrayList<>();
        final Set<String> seen=new HashSet<>();
        ArrayAdapter<String> adapter;
        TextView status;
        AlertDialog dialog;
        int pending,failed;
        boolean closed;
        Search(Activity activity,CatalogSource.Title original,String number) {
            this.activity=activity;this.original=original;this.number=number;
        }
        void show() {
            if(activity.isFinishing()||activity.isDestroyed()) {worker.shutdownNow();return;}
            LinearLayout panel=new LinearLayout(activity);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(24,12,24,0);
            status=new TextView(activity);
            panel.addView(status);
            ListView list=new ListView(activity);
            adapter=new ArrayAdapter<>(activity,android.R.layout.simple_list_item_1,labels);
            list.setAdapter(adapter);
            panel.addView(list,new LinearLayout.LayoutParams(-1,Ui.dp(activity,260)));
            list.setOnItemClickListener((p,v,index,id)->{
                if(index<0||index>=found.size()) return;
                Match match=found.get(index);
                dialog.dismiss();
                if(match.episode.external) {
                    CatalogSource source=CatalogSource.named(match.title.provider);
                    if(source!=null) CatalogActivity.external(activity,source,match.episode.url);
                } else activity.startActivity(openIntent(activity,match));
            });
            dialog=new AlertDialog.Builder(activity)
                .setTitle(R.string.other_sources)
                .setView(panel).setNegativeButton(R.string.cancel,null)
                .setNeutralButton(R.string.official_catalogs,(d,w)->OfficialCatalogs.show(activity,original.name,number))
                .create();
            dialog.setOnDismissListener(d->close());
            dialog.show();
            if(!number.isEmpty()) {
                for(CatalogSource source:CatalogSource.SOURCES) {
                    if(!PROVIDERS.contains(source.id())||source.id().equals(original.provider)) continue;
                    pending++;
                    worker.execute(()->{
                        List<Match> result;
                        boolean error=false;
                        try {result=matches(source,original,number);}
                        catch(IOException|RuntimeException e) {result=Collections.emptyList();error=true;}
                        final List<Match> hits=result;
                        final boolean failure=error;
                        main.post(()->complete(hits,failure));
                    });
                }
            }
            update();
            // The UI deadline does not relax HTTP access or retry policies.
            main.postDelayed(()->{
                if(closed||pending==0) return;
                failed+=pending;pending=0;
                worker.shutdownNow();update();
            },30000);
        }
        void complete(List<Match> hits,boolean failure) {
            if(closed||pending<=0||activity.isFinishing()||activity.isDestroyed()) return;
            pending--;if(failure) failed++;
            for(Match match:hits) {
                if(!seen.add(match.title.key()+":"+match.episode.id)) continue;
                found.add(match);
                labels.add(CatalogSource.label(match.title.provider)+" · "+match.title.name+"\n"
                    +CatalogActivity.label(activity,match.episode)
                    +(match.episode.credit.isEmpty()?"":" · "+match.episode.credit)
                    +" · "+activity.getString(match.episode.external?R.string.alternative_browser:R.string.alternative_reader));
            }
            adapter.notifyDataSetChanged();
            update();
            if(pending==0) worker.shutdown();
        }
        void update() {
            String detail=activity.getString(number.isEmpty()?R.string.alternative_unknown_number:
                pending>0?R.string.alternative_searching:found.isEmpty()?R.string.alternative_none:R.string.alternative_confirm);
            if(!number.isEmpty()) detail=original.name+" · "+number+"\n"+detail;
            if(failed>0) detail+="\n"+activity.getString(R.string.source_issues,failed);
            status.setText(detail);
        }
        void close() {
            closed=true;worker.shutdownNow();main.removeCallbacksAndMessages(null);
        }
    }
}
