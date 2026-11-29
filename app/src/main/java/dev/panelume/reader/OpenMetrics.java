package dev.panelume.reader;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.Arrays;

final class OpenMetrics {
    static final int LOCAL = 0, CACHED = 1, NETWORK = 2, NETWORK_WAIT = 3, NETWORK_RENDER = 4;
    static final int WINDOW = 20;
    private static final String FILE = "panelume_open_metrics";
    private static final long MAX_MS = 60 * 60 * 1000L;
    private static final int[] LABELS = {R.string.open_metrics_local, R.string.open_metrics_cached, R.string.open_metrics_network, R.string.open_metrics_wait, R.string.open_metrics_render};

    private OpenMetrics() {}
    static void record(Context context, int type, long started) {
        if (started <= 0) return;
        recordElapsed(context,type,SystemClock.elapsedRealtime()-started);
    }

    // Derive the scope from the installed manifest, not a manually maintained release string.
    static String scope(Context context) {
        try {
            android.content.pm.PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),0);
            return info.versionCode+"_"+info.versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    static synchronized void recordNetwork(Context context,long requested,long readerStarted,long firstPanel) {
        if(requested<=0 || readerStarted<requested || firstPanel<readerStarted
                || firstPanel-requested>MAX_MS) return;
        recordElapsed(context,NETWORK,firstPanel-requested);
        recordElapsed(context,NETWORK_WAIT,readerStarted-requested);
        recordElapsed(context,NETWORK_RENDER,firstPanel-readerStarted);
    }

    // Version-specific samples avoid comparing an upgraded build against its own old data.
    static synchronized void recordElapsed(Context context,int type,long elapsed) {
        if (type<0 || type>=LABELS.length || elapsed<0 || elapsed>MAX_MS) return;
        String scope=scope(context);
        if(scope==null) return;
        SharedPreferences prefs=context.getSharedPreferences(FILE,Context.MODE_PRIVATE);
        long[] previous=samples(prefs,scope,type);
        int start=Math.max(0,previous.length-WINDOW+1);
        StringBuilder next=new StringBuilder();
        for (int i=start;i<previous.length;i++) next.append(previous[i]).append(',');
        next.append(elapsed);
        prefs.edit().putString(key(scope,type),next.toString()).apply();
    }

    static String key(String scope,int type) { return "samples_"+scope+"_"+type; }

    private static long[] samples(SharedPreferences prefs,String scope,int type) {
        if(scope==null) return new long[0];
        String raw=prefs.getString(key(scope,type),"");
        if (raw.isEmpty() || raw.length()>WINDOW*9) return new long[0];
        String[] parts=raw.split(",");
        if (parts.length>WINDOW) return new long[0];
        long[] values=new long[parts.length];
        try {
            for (int i=0;i<parts.length;i++) {
                values[i]=Long.parseLong(parts[i]);
                if (values[i]<0 || values[i]>MAX_MS) return new long[0];
            }
        } catch (NumberFormatException e) { return new long[0]; }
        return values;
    }

    static double median(long[] values) {
        if (values.length==0) return Double.NaN;
        long[] ordered=values.clone();
        Arrays.sort(ordered);
        int middle=ordered.length/2;
        return ordered.length%2==1 ? ordered[middle] : (ordered[middle-1]+ordered[middle])/2.0;
    }

    static synchronized String report(Context context) {
        String scope=scope(context);
        SharedPreferences prefs=context.getSharedPreferences(FILE,Context.MODE_PRIVATE);
        StringBuilder text=new StringBuilder("Panelume opening metrics v1\n");
        text.append("build=").append(scope==null?"unknown":scope).append("\n");
        text.append("android_api=").append(android.os.Build.VERSION.SDK_INT).append("\n");
        String[] names={"local","cached","network_total","network_wait","network_reader"};
        for(int type=0;type<names.length;type++) {
            long[] values=samples(prefs,scope,type);
            text.append(names[type]).append(": n=").append(values.length);
            if(values.length>0) text.append(" last_ms=").append(values[values.length-1])
                .append(" median_ms=").append(median(values));
            text.append("\n");
        }
        return text.toString();
    }

    static String label(Context context, int type) {
        SharedPreferences prefs=context.getSharedPreferences(FILE,Context.MODE_PRIVATE);
        long[] values=samples(prefs,scope(context),type);
        String name=context.getString(LABELS[type]);
        return values.length==0 ? context.getString(R.string.open_metrics_empty,name)
            : context.getString(R.string.open_metrics_distribution,name,values[values.length-1]/1000.0,median(values)/1000.0,values.length);
    }
}
