package dev.panelume.reader;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

final class CatalogSearch extends LinearLayout {
    private final MainActivity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newFixedThreadPool(CatalogSource.SOURCES.size());
    private final List<Future<?>> tasks = new ArrayList<>();
    private final Map<String, List<CatalogSource.Title>> results = new LinkedHashMap<>();
    private final Map<String, String> failures = new LinkedHashMap<>();
    private final Set<String> pending = new HashSet<>();
    private final List<CatalogSource.Title> visible = new ArrayList<>();
    private final Runnable debounced = () -> fetch(false);
    private final EditText query;
    private final LinearLayout sourceTabs;
    private List<CatalogSource> activeSources;
    private TextView sourceSettings;
    private final FrameLayout body;
    private final LinearLayout notices;
    private final TextView status;
    private final TextView sourceIssues;
    private final ListView list;
    private final Results adapter;
    private String filter = "";
    private String lastQuery = "";
    private int revision;
    private boolean closed;

    CatalogSearch(MainActivity activity, String previous) {
        super(activity);
        this.activity = activity;
        activeSources=Prefs.discoverySources(activity);
        setOrientation(VERTICAL);
        setFocusableInTouchMode(true);

        LinearLayout heading = Ui.page(activity);
        Ui.pad(heading, 22, 18, 22, 0);
        Ui.add(heading, Ui.title(activity, activity.getString(R.string.search), 36), Ui.FILL, Ui.WRAP);
        Ui.gap(heading, 6);
        Ui.add(heading, Ui.label(activity, activity.getString(R.string.source_language), 13, Ui.MUTED), Ui.FILL, Ui.WRAP);
        Ui.gap(heading, 16);

        LinearLayout field = Ui.row(activity);
        field.setBackground(Ui.card(activity, Ui.SURFACE, 8));
        Ui.add(field, new Ui.Icon(activity, "search", Ui.ACCENT, 21), 45, 48);
        query = new EditText(activity);
        query.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        query.setTextSize(16);
        query.setTextColor(Ui.TEXT);
        query.setHintTextColor(Ui.SOFT);
        query.setHint(R.string.search_hint);
        query.setSingleLine();
        query.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(280)});
        Ui.pad(query, 0, 9, 8, 9);
        Ui.weighted(field, query);
        Ui.add(field, Ui.iconButton(activity, "next", activity.getString(R.string.search), Ui.SURFACE, Ui.ACCENT,
            () -> fetch(true)), 44, 48);
        Ui.add(heading, field, Ui.FILL, Ui.WRAP);
        Ui.gap(heading, 11);
        sourceTabs = Ui.row(activity);
        HorizontalScrollView sourceStrip = new HorizontalScrollView(activity);
        sourceStrip.setHorizontalScrollBarEnabled(false);
        sourceStrip.addView(sourceTabs, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP));
        Ui.add(heading, sourceStrip, Ui.FILL, Ui.WRAP);
        sourceButtons();
        sourceSettings=Ui.button(activity,sourceSettingsLabel(),false,this::manageSources);
        Ui.add(heading,sourceSettings,Ui.FILL,Ui.WRAP);
        Ui.gap(heading, 10);
        status = Ui.label(activity, "", 12, Ui.MUTED);
        Ui.add(heading, status, Ui.FILL, Ui.WRAP);
        sourceIssues = Ui.strong(activity, "", 12, Ui.ACCENT);
        Ui.pad(sourceIssues, 0, 7, 0, 7);
        sourceIssues.setOnClickListener(v -> showIssues());
        Ui.add(heading, sourceIssues, Ui.FILL, Ui.WRAP);
        Ui.gap(heading, 6);
        addView(heading, new LayoutParams(Ui.FILL, Ui.WRAP));

        body = new FrameLayout(activity);
        list = new ListView(activity);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        adapter = new Results();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            hideKeyboard();
            activity.startActivity(CatalogActivity.intent(activity, visible.get(position)));
        });
        body.addView(list, new FrameLayout.LayoutParams(Ui.FILL, Ui.FILL));
        notices = Ui.page(activity);
        body.addView(Ui.scroller(activity, notices), new FrameLayout.LayoutParams(Ui.FILL, Ui.FILL));
        addView(body, new LayoutParams(Ui.FILL, 0, 1));

        query.setText(previous);
        query.setSelection(query.length());
        query.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP)) {
                fetch(true);
                return true;
            }
            return false;
        });
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                main.removeCallbacks(debounced);
                cancel();
                lastQuery = "";
                results.clear();
                failures.clear();
                render();
                String term = query().trim();
                if (term.isEmpty()) Prefs.lastSearch(activity, "");
                if (term.length() >= 2) main.postDelayed(debounced, 520);
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        requestFocus();
        render();
        if (previous.trim().length() >= 2) main.post(debounced);
    }

    String query() { return query.getText().toString(); }

    private String sourceSettingsLabel() {
        return activity.getString(R.string.manage_discovery_sources_count,activeSources.size(),CatalogSource.SOURCES.size());
    }

    private void manageSources() {
        if(closed) return;
        List<CatalogSource> all=CatalogSource.SOURCES;
        Set<String> selected=new HashSet<>();
        for(CatalogSource source:activeSources) selected.add(source.id());
        CharSequence[] labels=new CharSequence[all.size()];
        boolean[] checked=new boolean[all.size()];
        for(int i=0;i<all.size();i++) {
            labels[i]=all.get(i).name();
            checked[i]=selected.contains(all.get(i).id());
        }
        AlertDialog dialog=new AlertDialog.Builder(activity)
            .setTitle(R.string.manage_discovery_sources)
            .setMultiChoiceItems(labels,checked,(d,index,enabled)->{
                String id=all.get(index).id();
                if(enabled) selected.add(id); else selected.remove(id);
            })
            .setNegativeButton(R.string.cancel,null)
            .setNeutralButton(R.string.all,(d,w)->{
                Set<String> every=new HashSet<>();
                for(CatalogSource source:all) every.add(source.id());
                applySources(every);
            })
            .setPositiveButton(R.string.save,null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(selected.isEmpty()) {
                android.widget.Toast.makeText(activity,R.string.manage_discovery_sources_empty,android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            applySources(selected);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void applySources(Set<String> enabled) {
        if(closed||!Prefs.discoverySources(activity,enabled)) return;
        main.removeCallbacks(debounced);
        cancel();
        activeSources=Prefs.discoverySources(activity);
        if(!enabled.contains(filter)) filter="";
        lastQuery="";
        results.clear();
        failures.clear();
        sourceButtons();
        sourceSettings.setText(sourceSettingsLabel());
        render();
        fetch(false);
    }

    private void sourceButtons() {
        sourceTabs.removeAllViews();
        sourceButton("", activity.getString(R.string.all));
        for (CatalogSource source : activeSources) {
            Ui.spacer(sourceTabs, 7);
            sourceButton(source.id(), source.name());
        }
    }

    private void sourceButton(String id, String label) {
        boolean current = filter.equals(id);
        TextView button = Ui.chip(activity, label, Ui.SURFACE, current ? Ui.ON_ACCENT : Ui.MUTED);
        button.setMinHeight(Ui.dp(activity, 42));
        button.setSelected(current);
        Ui.clickable(button, current ? Ui.ACCENT : Ui.SURFACE, 6, () -> {
            filter = id;
            sourceButtons();
            render();
        });
        Ui.add(sourceTabs, button, Ui.WRAP, Ui.WRAP);
    }

    private void fetch(boolean explicit) {
        if (closed) return;
        main.removeCallbacks(debounced);
        if (explicit) hideKeyboard();
        String term = query().trim();
        if (term.length() < 2) return;
        if (term.equals(lastQuery)) {
            if (explicit && !failures.isEmpty()) retryFailures();
            return;
        }
        cancel();
        lastQuery = term;
        Prefs.lastSearch(activity, term);
        results.clear();
        failures.clear();
        for (CatalogSource source : activeSources) launch(source, term);
        render();
    }

    private void launch(CatalogSource source, String term) {
        CatalogSource.Title known = source.knownTitle(term);
        if (known != null) {
            results.put(source.id(), Collections.singletonList(known));
            return;
        }
        int version = revision;
        pending.add(source.id());
        tasks.add(worker.submit(() -> {
            List<CatalogSource.Title> hits = null;
            String problem = null;
            try {
                hits = source.search(term);
                for (String alias : Names.searchAliases(term)) {
                    if (!hits.isEmpty() || Thread.currentThread().isInterrupted()) break;
                    hits = source.search(alias);
                }
            } catch (IOException | RuntimeException e) {
                problem = Fault.describe(activity, e, R.string.source_error);
            }
            List<CatalogSource.Title> found = hits;
            String message = problem;
            main.post(() -> {
                if (closed || version != revision) return;
                pending.remove(source.id());
                if (message != null) failures.put(source.id(), message);
                else results.put(source.id(), found);
                render();
            });
        }));
    }

    private void retryFailures() {
        if (closed || !query().trim().equals(lastQuery)) return;
        for (CatalogSource source : activeSources) {
            if (!failures.containsKey(source.id()) || pending.contains(source.id())) continue;
            failures.remove(source.id());
            launch(source, lastQuery);
        }
        render();
    }

    private void showIssues() {
        if (closed || failures.isEmpty()) return;
        StringBuilder details = new StringBuilder();
        for (Map.Entry<String, String> failure : failures.entrySet()) {
            if (details.length() > 0) details.append("\n\n");
            details.append(CatalogSource.label(failure.getKey())).append(" — ").append(failure.getValue());
        }
        new AlertDialog.Builder(activity)
            .setTitle(R.string.source_issues_title)
            .setMessage(details.toString())
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.retry, (dialog, which) -> retryFailures())
            .show();
    }

    private boolean isSearching() {
        return filter.isEmpty() ? !pending.isEmpty() : pending.contains(filter);
    }

    private void render() {
        visible.clear();
        for (CatalogSource source : activeSources) {
            if (!filter.isEmpty() && !filter.equals(source.id())) continue;
            List<CatalogSource.Title> hits = results.get(source.id());
            if (hits != null) visible.addAll(hits);
        }
        String notice = !visible.isEmpty() ? activity.getString(R.string.results_count, visible.size())
            : isSearching() ? activity.getString(R.string.searching) : "";
        if (!lastQuery.isEmpty() && !pending.isEmpty()) {
            String progress = activity.getString(R.string.search_source_progress,
                activeSources.size() - pending.size(), activeSources.size());
            notice = notice.isEmpty() ? progress : notice + " · " + progress;
        }
        status.setText(notice);
        status.setVisibility(notice.isEmpty() ? GONE : VISIBLE);
        sourceIssues.setText(activity.getString(R.string.source_issues, failures.size()));
        sourceIssues.setVisibility(failures.isEmpty() ? GONE : VISIBLE);
        adapter.notifyDataSetChanged();
        list.setVisibility(visible.isEmpty() ? GONE : VISIBLE);
        ((View) notices.getParent()).setVisibility(visible.isEmpty() ? VISIBLE : GONE);
        notices.removeAllViews();
        if (!visible.isEmpty()) return;
        Ui.gap(notices, 17);
        if (isSearching()) return;
        if (lastQuery.isEmpty()) {
            Ui.add(notices, new Ui.StripArt(activity), 115, 105);
            Ui.gap(notices, 12);
            Ui.add(notices, Ui.title(activity, activity.getString(R.string.search_intro), 25), Ui.FILL, Ui.WRAP);
            Ui.gap(notices, 7);
            Ui.add(notices, Ui.label(activity, activity.getString(R.string.search_intro_detail), 14, Ui.MUTED),
                Ui.FILL, Ui.WRAP);
            Ui.gap(notices, 16);
            Ui.add(notices, Ui.label(activity, activity.getString(R.string.search_examples), 13, Ui.ACCENT),
                Ui.FILL, Ui.WRAP);
            return;
        }
        if (failures.isEmpty() || (!filter.isEmpty() && !failures.containsKey(filter))) {
            Ui.add(notices, Ui.title(activity, activity.getString(R.string.no_results), 24), Ui.FILL, Ui.WRAP);
            Ui.gap(notices, 7);
            Ui.add(notices, Ui.label(activity, activity.getString(R.string.no_results_detail), 14, Ui.MUTED),
                Ui.FILL, Ui.WRAP);
        } else {
            for (Map.Entry<String, String> failure : failures.entrySet()) {
                if (!filter.isEmpty() && !filter.equals(failure.getKey())) continue;
                Ui.add(notices, Ui.label(activity, activity.getString(R.string.source_failed,
                    CatalogSource.label(failure.getKey()), failure.getValue()), 14, Ui.MUTED), Ui.FILL, Ui.WRAP);
                Ui.gap(notices, 8);
            }
            Ui.add(notices, Ui.button(activity, activity.getString(R.string.retry), false, this::retryFailures),
                Ui.FILL, Ui.WRAP);
        }
    }

    private void hideKeyboard() {
        InputMethodManager input = activity.getSystemService(InputMethodManager.class);
        if (input != null) input.hideSoftInputFromWindow(query.getWindowToken(), 0);
        query.clearFocus();
    }

    private void cancel() {
        revision++;
        pending.clear();
        for (Future<?> task : tasks) task.cancel(true);
        tasks.clear();
    }

    void close() {
        closed = true;
        main.removeCallbacks(debounced);
        cancel();
        worker.shutdownNow();
    }

    private final class Results extends BaseAdapter {
        @Override public int getCount() { return visible.size(); }
        @Override public CatalogSource.Title getItem(int position) { return visible.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View recycled, ViewGroup parent) {
            CatalogSource.Title hit = getItem(position);
            LinearLayout row = Ui.row(activity);
            Ui.pad(row, 22, 8, 18, 8);
            row.setMinimumHeight(Ui.dp(activity, 86));
            Ui.add(row, RemoteCovers.view(activity, hit, 5), 48, 64);
            Ui.spacer(row, 13);
            LinearLayout labels = Ui.column(activity);
            TextView name = Ui.strong(activity, hit.name, 16, Ui.TEXT);
            Ui.ellipsize(name, 2);
            Ui.add(labels, name, Ui.FILL, Ui.WRAP);
            Ui.gap(labels, 6);
            Ui.add(labels, Ui.label(activity, CatalogSource.label(hit.provider), 12, Ui.ACCENT), Ui.FILL, Ui.WRAP);
            Ui.weighted(row, labels);
            Ui.add(row, new Ui.Icon(activity, "next", Ui.SOFT, 17), 30, 36);
            LinearLayout cell = Ui.column(activity);
            Ui.add(cell, row, Ui.FILL, Ui.WRAP);
            Ui.rule(cell);
            return cell;
        }
    }
}
