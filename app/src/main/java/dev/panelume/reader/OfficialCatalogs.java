package dev.panelume.reader;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Official discovery destinations; deliberately not presented as downloadable chapters. */
final class OfficialCatalogs {
    private OfficialCatalogs() {}
    static String[] destinations(String title) {
        return new String[]{
            "https://manta.net/en/search?keyword="+Uri.encode(title),
            "https://www.tappytoon.com/en/comics/discover",
            "https://globalcomix.com/browse/en"
        };
    }
    static String knownEpisode(String title,String number) {
        if("my life as a loser 2".equals(Names.key(title)) && "3".equals(number))
            return "https://www.webtoons.com/en/drama/my-life-as-a-loser-2/episode-3/viewer?episode_no=4&title_no=6414";
        return "";
    }
    static void show(Activity activity,String title,String number) {
        if(activity.isFinishing()||activity.isDestroyed()) return;
        List<String> urls=new ArrayList<>(Arrays.asList(destinations(title)));
        List<String> labels=new ArrayList<>(Arrays.asList(
            "Manta · "+activity.getString(R.string.alternative_browser),
            "Tappytoon · "+activity.getString(R.string.alternative_browser),
            "GlobalComix · "+activity.getString(R.string.alternative_browser)));
        String exact=knownEpisode(title,number);
        if(!exact.isEmpty()) {
            urls.add(0,exact);
            labels.add(0,"WEBTOON · Episode 3 · "+activity.getString(R.string.alternative_browser));
        }
        new AlertDialog.Builder(activity).setTitle(R.string.official_catalogs)
            .setItems(labels.toArray(new String[0]),(d,i)->{
                try {activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(urls.get(i))));}
                catch(android.content.ActivityNotFoundException e) {
                    Toast.makeText(activity,R.string.source_unavailable,Toast.LENGTH_SHORT).show();
                }
            }).setNegativeButton(R.string.cancel,null).show();
    }
}
