package dev.panelume.reader;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

final class Prefs {
    private static final String FILE = "panelume_preferences";

    private Prefs() {}

    private static SharedPreferences values(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static String language(Context context) {
        return values(context).getString("language", "en").equals("ru") ? "ru" : "en";
    }

    static void language(Context context, String tag) {
        values(context).edit().putString("language", tag).apply();
    }

    static Context localized(Context context) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.setLocales(new LocaleList(Locale.forLanguageTag(language(context))));
        return context.createConfigurationContext(configuration);
    }

    static Locale locale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    static boolean ready(Context context) {
        return values(context).getBoolean("setup_finished", false);
    }

    static void finishSetup(Context context) {
        values(context).edit().putBoolean("setup_finished", true).apply();
    }

    static String lastSearch(Context context) {
        return values(context).getString("last_search", "");
    }

    static void lastSearch(Context context, String query) {
        values(context).edit().putString("last_search", query).apply();
    }

    // Only explicitly selected, validated portable preferences are written.
    static boolean restore(Context context, BackupSettings settings, int selected) {
        SharedPreferences.Editor editor = values(context).edit();
        int mask = selected & settings.available();
        if ((mask & BackupSettings.LANGUAGE) != 0) editor.putString("language", settings.language);
        if ((mask & BackupSettings.NETWORK) != 0) editor.putBoolean("unmetered", settings.unmetered);
        if ((mask & BackupSettings.SEARCH) != 0) editor.putString("last_search", settings.lastSearch);
        return mask == 0 || editor.commit();
    }

    // Device-local preference, keyed by stable provider/title ID, not display name.
    static String translationTeam(Context context,CatalogSource.Title title) {
        return context.getSharedPreferences("panelume_translation_teams",Context.MODE_PRIVATE)
            .getString(title.key(),"");
    }
    static void translationTeam(Context context,CatalogSource.Title title,String team) {
        SharedPreferences.Editor edit=context.getSharedPreferences("panelume_translation_teams",Context.MODE_PRIVATE).edit();
        if(team.isEmpty()) edit.remove(title.key());
        else edit.putString(title.key(),team);
        edit.apply();
    }

    // Discovery-only preferences. Disabled providers remain registered so
    // previously saved titles, downloads and next-chapter navigation still work.
    static java.util.List<CatalogSource> discoverySources(Context context) {
        java.util.Set<String> disabled=values(context).getStringSet("discovery_disabled_sources",java.util.Collections.emptySet());
        java.util.List<CatalogSource> enabled=new java.util.ArrayList<>();
        for(CatalogSource source:CatalogSource.SOURCES)
            if(!disabled.contains(source.id())) enabled.add(source);
        // Recover safely from an obsolete/corrupt all-disabled preference.
        return enabled.isEmpty()?new java.util.ArrayList<>(CatalogSource.SOURCES):enabled;
    }

    static boolean discoverySources(Context context,java.util.Set<String> enabled) {
        java.util.Set<String> disabled=new java.util.HashSet<>();
        for(CatalogSource source:CatalogSource.SOURCES)
            if(!enabled.contains(source.id())) disabled.add(source.id());
        if(disabled.size()==CatalogSource.SOURCES.size()) return false;
        values(context).edit().putStringSet("discovery_disabled_sources",disabled).apply();
        return true;
    }

    static boolean prepareNext(Context context) {
        return values(context).getBoolean("prepare_next",false);
    }

    static void prepareNext(Context context,boolean enabled) {
        values(context).edit().putBoolean("prepare_next",enabled).apply();
    }

    static boolean unmetered(Context context) {
        return values(context).getBoolean("unmetered", true);
    }

    static void unmetered(Context context, boolean enabled) {
        values(context).edit().putBoolean("unmetered", enabled).apply();
    }
}
