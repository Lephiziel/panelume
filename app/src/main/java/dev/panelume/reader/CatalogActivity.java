package dev.panelume.reader;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CatalogActivity extends PanelumeActivity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<CatalogSource.Episode> episodes = new ArrayList<>();
    private final Map<String, ShelfDb.Chapter> saved = new LinkedHashMap<>();
    private final Map<String, CatalogQueue.Job> jobs = new LinkedHashMap<>();
    private final Runnable heartbeat = this::tick;
    private ShelfDb shelf;
    private CatalogQueue queue;
    private CatalogSource.Title title;
    private CatalogSource source;
    private Rows rows;
    private TextView progress;
    private TextView readNow;
    private TextView openingStatus;
    private TextView openingAction;
    private TextView openingAlternatives;
    private TextView openingOtherSources;
    private android.app.AlertDialog alternativesDialog;
    private TextView openingDiagnostic;
    private TextView openingCancel;
    private TextView download;
    private TextView teamPreference;
    private final List<CatalogSource.Episode> automaticFeed=new ArrayList<>();
    private TextView notice;
    private TextView cancel;
    private TextView retry;
    private String awaiting = "";
    private String requestedEpisode = "";
    private boolean requestedRestart;
    private long requestedSince;
    private boolean awaitingRestart;
    private long awaitingSince;
    private String stateKey = "";
    private long localId;
    private boolean loading;
    private boolean feedLoaded;
    private boolean resumed;
    private boolean closed;
    private String problem = "";

    static Intent intent(Context context, CatalogSource.Title title) {
        return new Intent(context, CatalogActivity.class)
            .putExtra("provider", title.provider).putExtra("id", title.id).putExtra("name", title.name)
            .putExtra("url", title.url).putExtra("cover", title.cover).putExtra("description", title.description);
    }

    static Intent chapterListIntent(Context context,CatalogSource.Title title) {
        return intent(context,title).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    static Intent redownload(Context context, CatalogSource.Title title, String episode, boolean restart) {
        return redownload(context,title,episode,restart,android.os.SystemClock.elapsedRealtime());
    }

    static Intent redownload(Context context, CatalogSource.Title title, String episode, boolean restart,long since) {
        return chapterListIntent(context,title).putExtra("requested_episode",episode)
            .putExtra("requested_restart",restart).putExtra("requested_since",since);
    }

    private void readRequest(Intent incoming) {
        requestedEpisode=value(incoming,"requested_episode");
        requestedRestart=incoming.getBooleanExtra("requested_restart",false);
        requestedSince=incoming.getLongExtra("requested_since",0L);
    }

    static ShelfDb.Chapter readyRequested(Map<String,ShelfDb.Chapter> saved,String id,java.io.File root) {
        if(id.isEmpty()) return null;
        ShelfDb.Chapter chapter=saved.get(id);
        return chapter!=null && chapter.available(root)?chapter:null;
    }

    @Override protected void onNewIntent(Intent incoming) {
        super.onNewIntent(incoming);
        setIntent(incoming);
        // A reader may reopen a catalogue already lower in the activity stack.
        // Clear stale pending-open state before recreating it for the selected title.
        awaiting="";
        awaitingSince=0L;
        awaitingRestart=false;
        // recreate() saves the activity fields; keep the incoming request there,
        // rather than restoring an empty request over the new Intent.
        readRequest(incoming);
        // Stop the old title's callbacks before onResume or a pending feed
        // response can consume the new title's request during recreation.
        closed=true;
        main.removeCallbacks(heartbeat);
        recreate();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = getIntent();
        title = new CatalogSource.Title(value(intent, "provider"), value(intent, "id"), value(intent, "name"),
            value(intent, "url"), value(intent, "cover"), value(intent, "description"));
        source = CatalogSource.named(title.provider);
        if (source == null || title.id.isEmpty()) {
            finish();
            return;
        }
        shelf = ShelfDb.get(this);
        queue = new CatalogQueue(shelf);
        localId = queue.seriesId(title);
        if (state != null) {
            awaiting = state.getString("awaiting", "");
            awaitingSince = state.getLong("awaiting_since", 0L);
            awaitingRestart = state.getBoolean("awaiting_restart");
            requestedEpisode = state.getString("requested_episode","");
            requestedRestart = state.getBoolean("requested_restart");
            requestedSince = state.getLong("requested_since",0L);
        } else {
            readRequest(intent);
        }
        build();
        load();
    }

    private static String value(Intent intent, String key) {
        String value = intent.getStringExtra(key);
        return value == null ? "" : value;
    }

    private void build() {
        LinearLayout root = Ui.screen(this);
        LinearLayout toolbar = Ui.toolbar(this, source.name(), this::finish);
        Ui.add(toolbar, Ui.iconButton(this, "download", getString(R.string.downloads), Ui.BG, Ui.ACCENT,
            () -> startActivity(new Intent(this, DownloadsActivity.class))), 48, 48);
        Ui.add(toolbar, Ui.iconButton(this, "external", getString(R.string.external_open, source.name()), Ui.BG, Ui.MUTED,
            () -> external(this, source, title.url)), 48, 48);
        Ui.add(root, toolbar, Ui.FILL, Ui.WRAP);
        Ui.rule(root);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        list.addHeaderView(header(), null, false);
        rows = new Rows();
        list.setAdapter(rows);
        list.setOnItemClickListener((parent, view, position, id) -> {
            int index = position - list.getHeaderViewsCount();
            if (index >= 0 && index < episodes.size()) chooseRelease(episodes.get(index));
        });
        list.setOnItemLongClickListener((parent,view,position,id)->{
            int index=position-list.getHeaderViewsCount();
            if(index<0 || index>=episodes.size()) return false;
            findAlternatives(episodes.get(index));
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(Ui.FILL, 0, 1));
        Ui.enter(list, 8, 0);
    }

    private View header() {
        LinearLayout page = Ui.page(this);
        Ui.pad(page, 22, 18, 22, 8);
        LinearLayout hero = Ui.row(this);
        hero.setGravity(Gravity.TOP);
        Ui.add(hero, RemoteCovers.poster(this, title, 6), 90, 123);
        Ui.spacer(hero, 15);
        LinearLayout text = Ui.column(this);
        Ui.add(text, Ui.overline(this, source.name(), Ui.ACCENT), Ui.FILL, Ui.WRAP);
        Ui.gap(text, 8);
        TextView name = Ui.title(this, title.name, 30);
        Ui.ellipsize(name, 4);
        Ui.add(text, name, Ui.FILL, Ui.WRAP);
        Ui.gap(text, 8);
        Ui.add(text, Ui.label(this, getString(R.string.source_language), 13, Ui.MUTED), Ui.FILL, Ui.WRAP);
        Ui.weighted(hero, text);
        Ui.add(page, hero, Ui.FILL, Ui.WRAP);
        if (!title.description.isEmpty()) {
            Ui.gap(page, 14);
            TextView synopsis = Ui.label(this, title.description, 14, Ui.MUTED);
            Ui.ellipsize(synopsis, 3);
            synopsis.setOnClickListener(v -> synopsis.setMaxLines(synopsis.getMaxLines() == 3 ? 16 : 3));
            Ui.add(page, synopsis, Ui.FILL, Ui.WRAP);
        }
        Ui.gap(page, 17);
        readNow = Ui.button(this, getString(R.string.start_reading), true, () -> {
            CatalogSource.Episode episode = firstToRead();
            if (episode != null) open(episode);
        });
        Ui.add(page, readNow, Ui.FILL, Ui.WRAP);
        Ui.gap(page, 8);
        download = Ui.button(this, getString(R.string.download_all), false, this::downloadAll);
        Ui.add(page, download, Ui.FILL, Ui.WRAP);
        teamPreference=Ui.button(this,getString(R.string.translation_preferred),false,this::chooseTeam);
        Ui.add(page,teamPreference,Ui.FILL,Ui.WRAP);
        teamPreference.setVisibility(View.GONE);
        openingStatus = Ui.label(this, "", 14, Ui.MUTED);
        Ui.add(page, openingStatus, Ui.FILL, Ui.WRAP);
        openingAction = Ui.button(this, getString(R.string.retry_download), false, () -> {
            CatalogSource.Episode episode = awaitingEpisode();
            if (episode != null) open(episode);
        });
        Ui.add(page, openingAction, Ui.FILL, Ui.WRAP);
        openingAlternatives=Ui.button(this,getString(R.string.translation_choose),false,()->{
            CatalogSource.Episode row=alternativeRow(episodes,awaiting);
            if(row!=null) chooseRelease(row);
        });
        Ui.add(page,openingAlternatives,Ui.FILL,Ui.WRAP);
        openingOtherSources=Ui.button(this,getString(R.string.chapter_other_sources),false,()->{
            CatalogSource.Episode episode=awaitingEpisode();
            if(episode!=null) findAlternatives(episode);
        });
        Ui.add(page,openingOtherSources,Ui.FILL,Ui.WRAP);
        openingDiagnostic=Ui.button(this,getString(R.string.download_share_diagnostic),false,()->{
            CatalogQueue.Job job=jobs.get(awaiting);
            if(job==null || job.state!=CatalogQueue.FAILED) return;
            Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,DownloadDiagnostic.report(this,job));
            startActivity(Intent.createChooser(share,getString(R.string.download_share_diagnostic)));
        });
        Ui.add(page,openingDiagnostic,Ui.FILL,Ui.WRAP);
        openingCancel = Ui.button(this, getString(R.string.cancel_download), false, () -> {
            CatalogQueue.Job job = jobs.get(awaiting);
            if (job != null && job.state != CatalogQueue.FAILED) queue.cancel(job.id);
            awaiting = "";
            refresh(true);
        });
        Ui.add(page, openingCancel, Ui.FILL, Ui.WRAP);
        Ui.gap(page, 8);
        progress = Ui.label(this, "", 12, Ui.MUTED);
        Ui.add(page, progress, Ui.FILL, Ui.WRAP);
        cancel = Ui.button(this, getString(R.string.cancel_remaining), false, () -> {
            queue.cancelSeries(localId);
            refresh(true);
        });
        Ui.add(page, cancel, Ui.FILL, Ui.WRAP);
        Ui.gap(page, 20);
        Ui.rule(page);
        Ui.gap(page, 13);
        Ui.add(page, Ui.title(this, getString(R.string.chapters), 25), Ui.FILL, Ui.WRAP);
        Ui.gap(page, 8);
        notice = Ui.label(this, "", 14, Ui.MUTED);
        Ui.add(page, notice, Ui.FILL, Ui.WRAP);
        retry = Ui.button(this, getString(R.string.retry), false, this::load);
        Ui.add(page, retry, Ui.FILL, Ui.WRAP);
        return page;
    }

    private void load() {
        if (loading || closed) return;
        loading = true;
        problem = "";
        refresh(true);
        List<String> preferred = queue.preferredEpisodeIds(localId,
            requestedEpisode.isEmpty() ? awaiting : requestedEpisode);
        worker.execute(() -> {
            List<CatalogSource.Episode> found;
            String error = "";
            try {
                found = source.displayEpisodes(title, preferred);
            } catch (IOException | RuntimeException e) {
                error = Fault.describe(this, e, R.string.source_error);
                found = Collections.emptyList();
            }
            List<CatalogSource.Episode> feed = found;
            String failure = error;
            main.post(() -> {
                if (closed) return;
                loading = false;
                feedLoaded = failure.isEmpty();
                problem = failure;
                automaticFeed.clear();
                automaticFeed.addAll(feed);
                applyTeam();
                refresh(true);
            });
        });
    }

    private void applyTeam() {
        episodes.clear();
        episodes.addAll(TranslationPreference.apply(automaticFeed,Prefs.translationTeam(this,title),
            requestedEpisode.isEmpty()?awaiting:requestedEpisode));
    }

    private void chooseTeam() {
        Map<String,String> groups=TranslationPreference.teams(automaticFeed);
        List<String> ids=new ArrayList<>(groups.keySet());
        ids.add(0,"");
        CharSequence[] labels=new CharSequence[ids.size()];
        labels[0]=getString(R.string.translation_automatic);
        for(int i=1;i<ids.size();i++) labels[i]=groups.get(ids.get(i))+" · "+ids.get(i);
        String current=Prefs.translationTeam(this,title);
        new android.app.AlertDialog.Builder(this).setTitle(R.string.translation_preferred)
            .setSingleChoiceItems(labels,ids.indexOf(current),(dialog,index)->{
                Prefs.translationTeam(this,title,ids.get(index));
                applyTeam();
                refresh(true);
                dialog.dismiss();
            }).setNegativeButton(R.string.cancel,null).show();
    }

    private void tick() {
        refresh(false);
        if (resumed && !closed) main.postDelayed(heartbeat, 750);
    }

    private void refresh(boolean force) {
        if (source == null || closed) return;
        saved.clear();
        jobs.clear();
        if (localId > 0) {
            for (CatalogQueue.Job job : queue.jobs(localId)) jobs.put(job.episode.id, job);
            for (ShelfDb.Chapter chapter : shelf.chapters(localId)) saved.put(chapter.catalogId, chapter);
        }
        if (!feedLoaded && !loading) {
            episodes.clear();
            for (ShelfDb.Chapter chapter : saved.values()) {
                episodes.add(new CatalogSource.Episode(chapter.catalogId, chapter.number, chapter.caption,
                    title.url, chapter.credit, false));
            }
        }
        StringBuilder snapshot = new StringBuilder();
        for (ShelfDb.Chapter chapter : saved.values()) snapshot.append(chapter.id).append('/').append(chapter.opened)
            .append('/').append(chapter.done).append('/').append(chapter.available(shelf.root)).append(';');
        for (CatalogQueue.Job job : jobs.values()) snapshot.append(job.id).append('/').append(job.state).append('/')
            .append(job.current).append('/').append(job.total).append('/').append(job.error)
            .append('/').append(job.diagnostic).append(';');
        snapshot.append(DownloadService.active).append(DownloadService.allowBulk(this));
        String key = snapshot.toString();
        if (force || !key.equals(stateKey)) {
            stateKey = key;
            updateHeader();
            rows.notifyDataSetChanged();
        }
        if (resumed && !requestedEpisode.isEmpty()) {
            ShelfDb.Chapter ready=readyRequested(saved,requestedEpisode,shelf.root);
            if (ready!=null) {
                boolean restart=requestedRestart;
                long since=requestedSince;
                requestedEpisode="";
                awaiting="";
                updateHeader();
                startActivity(ReaderActivity.intent(this,ready.id,restart,since,true));
                return;
            }
        }
        if (resumed && feedLoaded && !requestedEpisode.isEmpty()) {
            String id = requestedEpisode;
            boolean restart = requestedRestart;
            long since=requestedSince;
            requestedEpisode = "";
            for (CatalogSource.Episode row : episodes) {
                CatalogSource.Episode episode=row.release(id);
                if (episode!=null && !episode.external) {
                    selectRelease(row,episode);
                    open(episode,restart,since);
                    return;
                }
            }
            Toast.makeText(this,R.string.offline_redownload_unavailable,Toast.LENGTH_LONG).show();
        }
        if (resumed && !awaiting.isEmpty()) {
            ShelfDb.Chapter chapter = saved.get(awaiting);
            CatalogQueue.Job job = jobs.get(awaiting);
            if (chapter != null && chapter.available(shelf.root)) {
                awaiting = "";
                updateHeader();
                startActivity(ReaderActivity.intent(this, chapter.id, awaitingRestart, awaitingSince, true));
            } else if (job == null && !loading) {
                awaiting = "";
                updateHeader();
            }
        }
    }

    static CatalogSource.Episode alternativeRow(List<CatalogSource.Episode> feed,String id) {
        if(id.isEmpty()) return null;
        for(CatalogSource.Episode row:feed)
            if(row.releases().size()>1 && row.release(id)!=null) return row;
        return null;
    }

    private CatalogSource.Episode awaitingEpisode() {
        for (CatalogSource.Episode row : episodes) {
            CatalogSource.Episode episode=row.release(awaiting);
            if(episode!=null) return episode;
        }
        CatalogQueue.Job job = jobs.get(awaiting);
        return job == null ? null : job.episode;
    }

    private CatalogSource.Episode firstToRead() {
        CatalogSource.Episode first = null;
        CatalogSource.Episode resumed = null;
        long latest = 0;
        for (CatalogSource.Episode episode : episodes) {
            ShelfDb.Chapter stored = saved.get(episode.id);
            if (stored != null && !stored.done && stored.opened > latest) {
                latest = stored.opened;
                resumed = episode;
            }
            if (first == null && (stored == null || !stored.done)) first = episode;
        }
        return resumed != null ? resumed : first != null ? first : episodes.isEmpty() ? null : episodes.get(0);
    }

    private void updateHeader() {
        Map<String,String> groups=TranslationPreference.teams(automaticFeed);
        String preferredTeam=Prefs.translationTeam(this,title);
        teamPreference.setVisibility(feedLoaded && (!groups.isEmpty() || !preferredTeam.isEmpty())?View.VISIBLE:View.GONE);
        teamPreference.setText(getString(R.string.translation_preferred_value,preferredTeam.isEmpty()
            ?getString(R.string.translation_automatic):groups.getOrDefault(preferredTeam,preferredTeam)));
        CatalogSource.Episode first = firstToRead();
        boolean busy = !awaiting.isEmpty() && jobs.containsKey(awaiting);
        readNow.setVisibility(first != null && !busy ? View.VISIBLE : View.GONE);
        if (first != null) {
            ShelfDb.Chapter stored = saved.get(first.id);
            readNow.setText(stored != null && stored.opened > 0 && !stored.done
                ? getString(R.string.resume) : getString(R.string.open_selected_chapter, label(this, first)));
        }
        CatalogQueue.Job opening = jobs.get(awaiting);
        boolean activeOpening = opening != null;
        boolean failedOpening = activeOpening && opening.state == CatalogQueue.FAILED;
        openingStatus.setVisibility(activeOpening ? View.VISIBLE : View.GONE);
        openingAction.setVisibility(failedOpening ? View.VISIBLE : View.GONE);
        openingAlternatives.setVisibility(failedOpening && alternativeRow(episodes,awaiting)!=null?View.VISIBLE:View.GONE);
        openingDiagnostic.setVisibility(failedOpening?View.VISIBLE:View.GONE);
        openingOtherSources.setVisibility(failedOpening?View.VISIBLE:View.GONE);
        openingCancel.setVisibility(activeOpening ? View.VISIBLE : View.GONE);
        if (activeOpening) {
            openingStatus.setText(getString(R.string.opening_status, label(this, opening.episode),
                DownloadStatus.label(this, opening)));
            openingAction.setText(CatalogQueue.ACCESS.equals(opening.error)
                ? getString(R.string.external_open, source.name()) : getString(R.string.retry_download));
            openingCancel.setText(failedOpening ? R.string.cancel : R.string.cancel_download);
        }
        int eligible = 0;
        int count = 0;
        int queued = 0;
        int missing = 0;
        for (CatalogSource.Episode episode : episodes) {
            CatalogQueue.Job job = jobs.get(episode.id);
            ShelfDb.Chapter stored = saved.get(episode.id);
            if (stored != null && stored.available(shelf.root)) {
                count++;
                eligible++;
                continue;
            }
            if (episode.external || (job != null && CatalogQueue.ACCESS.equals(job.error))) continue;
            eligible++;
            if (job != null && job.state != CatalogQueue.FAILED) queued++;
            else missing++;
        }
        boolean canDownload = feedLoaded && missing > 0;
        download.setEnabled(canDownload);
        download.setAlpha(canDownload ? 1f : .55f);
        download.setVisibility(feedLoaded && eligible > 0 ? View.VISIBLE : View.GONE);
        download.setText(eligible > 0 && eligible == count ? R.string.all_offline
            : count > 0 ? R.string.download_missing : R.string.download_all);
        String summary = eligible > 0 ? getString(R.string.downloaded_count, count, eligible) : "";
        if (queued > 0) summary += " · " + getString(R.string.series_download_count, queued);
        progress.setText(summary);
        progress.setVisibility(summary.isEmpty() ? View.GONE : View.VISIBLE);
        cancel.setVisibility(queued > 0 ? View.VISIBLE : View.GONE);

        String state = loading ? getString(R.string.loading_chapters) : problem;
        if (feedLoaded && episodes.isEmpty()) state = getString(R.string.no_online_chapters);
        notice.setText(state);
        notice.setVisibility(state.isEmpty() ? View.GONE : View.VISIBLE);
        retry.setVisibility(problem.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void selectRelease(CatalogSource.Episode row,CatalogSource.Episode release) {
        int index=episodes.indexOf(row);
        if(index>=0) {
            episodes.set(index,release.withAlternatives(row.releases()));
            rows.notifyDataSetChanged();
            updateHeader();
        }
    }

    private void findAlternatives(CatalogSource.Episode episode) {
        if(closed || isFinishing() || alternativesDialog!=null) return;
        String chapter=ChapterAlternatives.number(title.provider,episode);
        String query=title.name;
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);
        LinearLayout content=Ui.column(this);
        Ui.pad(content,16,8,16,12);
        scroll.addView(content);
        Ui.add(content,Ui.label(this,getString(R.string.chapter_alternative_note),13,Ui.MUTED),Ui.FILL,Ui.WRAP);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle(chapter.isEmpty()?query:getString(R.string.chapter_alternative_title,query,chapter))
            .setView(scroll).setNegativeButton(R.string.cancel,null).create();
        alternativesDialog=dialog;
        ExecutorService searches=Executors.newFixedThreadPool(3);
        dialog.setOnDismissListener(d->{
            searches.shutdownNow();
            if(alternativesDialog==dialog) alternativesDialog=null;
        });
        String official=ChapterAlternatives.officialChapter(query,chapter,title.provider);
        if(!official.isEmpty()) {
            Ui.add(content,Ui.button(this,getString(R.string.chapter_official_webtoon,chapter),false,()->{
                dialog.dismiss();
                external(this,CatalogSource.named("webtoon"),official);
            }),Ui.FILL,Ui.WRAP);
        }
        for(CatalogSource other:ChapterAlternatives.sources(title.provider,Prefs.discoverySources(this))) {
            Ui.gap(content,8);
            LinearLayout section=Ui.column(this);
            Ui.add(content,section,Ui.FILL,Ui.WRAP);
            Ui.add(section,Ui.label(this,getString(R.string.chapter_source_searching,other.name()),14,Ui.MUTED),Ui.FILL,Ui.WRAP);
            searches.execute(()->{
                List<ChapterAlternatives.Match> matches;
                boolean failed=false;
                try {matches=ChapterAlternatives.find(other,query,chapter);}
                catch(IOException | RuntimeException unavailable) {matches=Collections.emptyList();failed=true;}
                final List<ChapterAlternatives.Match> found=matches;
                final boolean unavailable=failed;
                main.post(()->{
                    if(closed || alternativesDialog!=dialog || !dialog.isShowing()) return;
                    section.removeAllViews();
                    if(found.isEmpty()) {
                        Ui.add(section,Ui.label(this,getString(unavailable?R.string.chapter_source_unavailable:R.string.chapter_source_no_match,
                            other.name()),14,Ui.MUTED),Ui.FILL,Ui.WRAP);
                        return;
                    }
                    for(ChapterAlternatives.Match match:found) {
                        String label=match.episode==null
                            ?getString(R.string.chapter_source_title_only,other.name(),match.title.name)
                            :getString(R.string.chapter_source_match,other.name(),match.title.name,
                                label(this,match.episode)+(match.episode.credit.isEmpty()?"":" · "+match.episode.credit));
                        Ui.add(section,Ui.button(this,label,false,()->{
                            dialog.dismiss();
                            if(match.episode!=null && match.episode.external) {
                                external(this,other,match.episode.url);
                                return;
                            }
                            // Separate catalogue and release identity: no implicit progress merge.
                            Intent target=intent(this,match.title);
                            if(match.episode!=null) target.putExtra("requested_episode",match.episode.id)
                                .putExtra("requested_since",android.os.SystemClock.elapsedRealtime());
                            startActivity(target);
                        }),Ui.FILL,Ui.WRAP);
                    }
                });
            });
        }
        Ui.gap(content,12);
        Ui.add(content,Ui.label(this,getString(R.string.chapter_publisher_catalogs),14,Ui.MUTED),Ui.FILL,Ui.WRAP);
        for(int i=0;i<ChapterAlternatives.PUBLISHER_NAMES.length;i++) {
            final int index=i;
            Ui.add(content,Ui.button(this,getString(R.string.chapter_publisher_browser,ChapterAlternatives.PUBLISHER_NAMES[i]),false,()->{
                dialog.dismiss();
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(ChapterAlternatives.publisherSearch(index,query))));
                } catch(android.content.ActivityNotFoundException missing) {
                    Toast.makeText(this,R.string.source_unavailable,Toast.LENGTH_SHORT).show();
                }
            }),Ui.FILL,Ui.WRAP);
        }
        dialog.show();
    }

    private void chooseRelease(CatalogSource.Episode row) {
        List<CatalogSource.Episode> releases=row.releases();
        if(releases.size()==1) {open(row);return;}
        CharSequence[] labels=new CharSequence[releases.size()];
        for(int i=0;i<releases.size();i++) {
            CatalogSource.Episode release=releases.get(i);
            ShelfDb.Chapter chapter=saved.get(release.id);
            CatalogQueue.Job job=jobs.get(release.id);
            String group=release.credit.isEmpty()?getString(R.string.translation_unknown):release.credit;
            String status=chapter!=null&&chapter.available(shelf.root)
                ?getString(chapter.done?R.string.read:R.string.offline_available)
                :job!=null?DownloadStatus.label(this,job):"";
            // Include the distinct release ID even when two uploads share a group.
            labels[i]=group+" · "+release.id.substring(release.id.lastIndexOf('/')+1)
                +(status.isEmpty()?"":"\n"+status);
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.translation_choose))
            .setItems(labels,(dialog,index)->{
                CatalogSource.Episode release=releases.get(index);
                selectRelease(row,release);
                open(release);
            }).setNegativeButton(R.string.cancel,null).show();
    }

    private void open(CatalogSource.Episode episode) {
        open(episode,episode.id.equals(awaiting) && awaitingRestart);
    }

    private void open(CatalogSource.Episode episode, boolean restart) {
        open(episode,restart,0L);
    }

    private void open(CatalogSource.Episode episode, boolean restart,long since) {
        ShelfDb.Chapter stored = saved.get(episode.id);
        if (stored != null && stored.available(shelf.root)) {
            // Explicitly opening another saved chapter must not leave a stale
            // automatic-open request armed; queued jobs are not cancelled.
            awaiting="";
            requestedEpisode="";
            if(since>0) startActivity(ReaderActivity.intent(this,stored.id,restart,since,true));
            else startActivity(ReaderActivity.intent(this, stored.id, restart));
            return;
        }
        if (!feedLoaded) {
            Toast.makeText(this,R.string.offline_redownload_unavailable,Toast.LENGTH_LONG).show();
            return;
        }
        CatalogQueue.Job job = jobs.get(episode.id);
        if (episode.external || (job != null && CatalogQueue.ACCESS.equals(job.error))) {
            awaiting = "";
            external(this, source, episode.url);
            refresh(true);
            return;
        }
        awaiting = episode.id;
        awaitingRestart = restart;
        awaitingSince = since>0 ? since : android.os.SystemClock.elapsedRealtime();
        localId = queue.enqueue(title, Collections.singletonList(episode), false);
        DownloadService.begin(this, false);
        refresh(true);
    }

    private void downloadAll() {
        localId = queue.enqueue(title, episodes, true);
        DownloadService.begin(this, true);
        refresh(true);
    }

    static void external(Context context, CatalogSource source, String address) {
        try {
            CatalogHttp.check(address, source::accepts);
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
        } catch (IOException | android.content.ActivityNotFoundException e) {
            Toast.makeText(context, R.string.source_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    static String label(Context context, CatalogSource.Episode episode) {
        if (!episode.name.isEmpty()) return episode.name;
        String number = episode.number.isEmpty() ? episode.id : episode.number;
        return context.getString(R.string.chapter_label, number);
    }

    @Override protected void onResume() {
        super.onResume();
        if (source == null || isFinishing()) return;
        resumed = true;
        tick();
    }

    @Override protected void onPause() {
        resumed = false;
        main.removeCallbacks(heartbeat);
        super.onPause();
    }

    @Override protected void onDestroy() {
        closed = true;
        worker.shutdownNow();
        if(alternativesDialog!=null) alternativesDialog.dismiss();
        main.removeCallbacks(heartbeat);
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("awaiting", awaiting);
        state.putLong("awaiting_since", awaitingSince);
        state.putBoolean("awaiting_restart", awaitingRestart);
        state.putString("requested_episode", requestedEpisode);
        state.putBoolean("requested_restart", requestedRestart);
        state.putLong("requested_since",requestedSince);
    }

    private final class Rows extends BaseAdapter {
        @Override public int getCount() { return episodes.size(); }
        @Override public CatalogSource.Episode getItem(int position) { return episodes.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View recycled, ViewGroup parent) {
            CatalogSource.Episode episode = getItem(position);
            ShelfDb.Chapter stored = saved.get(episode.id);
            CatalogQueue.Job job = jobs.get(episode.id);
            boolean ready = stored != null && stored.available(shelf.root);
            boolean external = !ready && (episode.external || (job != null && CatalogQueue.ACCESS.equals(job.error)));
            LinearLayout row = Ui.row(CatalogActivity.this);
            Ui.pad(row, 22, 11, 18, 11);
            row.setMinimumHeight(Ui.dp(CatalogActivity.this, 69));
            TextView number = Ui.strong(CatalogActivity.this, episode.number.isEmpty() ? "·" : episode.number,
                14, Ui.ACCENT);
            Ui.ellipsize(number, 1);
            number.setMinWidth(Ui.dp(CatalogActivity.this, 36));
            Ui.add(row, number, Ui.WRAP, Ui.WRAP);
            Ui.spacer(row, 10);
            LinearLayout text = Ui.column(CatalogActivity.this);
            TextView name = Ui.strong(CatalogActivity.this, label(CatalogActivity.this, episode), 15, Ui.TEXT);
            Ui.ellipsize(name, 2);
            Ui.add(text, name, Ui.FILL, Ui.WRAP);
            Ui.gap(text, 4);
            String status = external ? getString(R.string.external_open, source.name())
                : ready ? getString(stored.done ? R.string.read : stored.opened > 0 ? R.string.in_progress
                    : R.string.offline_available) : job != null ? DownloadStatus.label(CatalogActivity.this, job)
                    : stored != null ? getString(R.string.offline_redownload) : "";
            if (stored != null && !ready && stored.done) status += " · " + getString(R.string.read);
            if (!episode.credit.isEmpty()) status += (status.isEmpty() ? "" : " · ") + episode.credit;
            if(episode.releases().size()>1) status+=(status.isEmpty()?"":" · ")
                +getString(R.string.translation_count,episode.releases().size());
            if(job!=null && job.state==CatalogQueue.FAILED)
                status+=(status.isEmpty()?"":" · ")+getString(R.string.chapter_other_sources_hint);
            if (!status.isEmpty()) Ui.add(text, Ui.label(CatalogActivity.this, status, 12,
                stored != null && stored.done ? Ui.MINT : Ui.MUTED), Ui.FILL, Ui.WRAP);
            Ui.weighted(row, text);
            Ui.add(row, new Ui.Icon(CatalogActivity.this, external ? "external" : ready ? "done" : "next",
                ready ? Ui.MINT : Ui.SOFT, 18), 30, 36);
            LinearLayout cell = Ui.column(CatalogActivity.this);
            Ui.add(cell, row, Ui.FILL, Ui.WRAP);
            Ui.rule(cell);
            return cell;
        }
    }
}
