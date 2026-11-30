package dev.panelume.reader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A display preference only; existing chapter IDs, jobs and archives are never changed. */
final class TranslationPreference {
    private TranslationPreference() {}

    static Map<String,String> teams(List<CatalogSource.Episode> feed) {
        Map<String,String> groups=new LinkedHashMap<>();
        for(CatalogSource.Episode row:feed) for(CatalogSource.Episode release:row.releases()) {
            if(release.scanGroup.isEmpty()) continue;
            String name=release.credit.isEmpty()?release.scanGroup:release.credit;
            String old=groups.get(release.scanGroup);
            if(old==null || old.equals(release.scanGroup)) groups.put(release.scanGroup,name);
        }
        return groups;
    }

    static List<CatalogSource.Episode> apply(List<CatalogSource.Episode> feed,String team,String exactId) {
        List<CatalogSource.Episode> result=new ArrayList<>(feed.size());
        for(CatalogSource.Episode row:feed) {
            CatalogSource.Episode selected=exactId.isEmpty()?null:row.release(exactId);
            if(selected==null && !team.isEmpty()) {
                // Keep a saved/queued representative if it already belongs to this team.
                if(team.equals(row.scanGroup)) selected=row;
                else for(CatalogSource.Episode release:row.releases()) {
                    if(team.equals(release.scanGroup)) {selected=release;break;}
                }
            }
            if(selected==null || selected==row) result.add(row);
            else result.add(selected.withAlternatives(row.releases()));
        }
        return result;
    }
}
