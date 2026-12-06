package dev.panelume.reader;

import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Anonymous catalogue and reader endpoints; English chapters only. */
final class MangaBallSource implements CatalogSource {
    private static final String WEB="https://mangaball.net";
    private static final String API=WEB+"/api/v1";
    private static final String ID="[A-Za-z0-9][A-Za-z0-9_-]{0,119}";
    private final CatalogHttp http;

    MangaBallSource(CatalogHttp http){this.http=http;}
    public String id(){return "mangaball";}
    public String name(){return "MangaBall";}
    public boolean accepts(String host){return host.equals("mangaball.net")||host.equals("mangaball.com");}
    public boolean imageHost(String host){
        return accepts(host)||host.endsWith(".poke-black-and-white.net")||host.endsWith(".red-and-blue.net");
    }
    private boolean apiHost(String host){return host.equals("mangaball.net");}

    public List<Title> search(String query)throws IOException{
        if(query.startsWith("https://"))return Collections.emptyList();
        return parseTitles(http.text(API+"/title/search-advanced?page=1&limit=24&tag_mode=AND"
            +"&adult_mode=no_18&chapterLanguage=en&keyword="+Uri.encode(query),
            "application/json",this::apiHost));
    }
    List<Title> parseTitles(String body)throws IOException{
        try{
            JSONArray data=new JSONObject(body).getJSONArray("data");
            Map<String,Title> result=new LinkedHashMap<>();
            for(int i=0;i<data.length();i++){
                JSONObject row=data.getJSONObject(i);
                String id=row.optString("id","");
                String name=row.optString("name","").trim();
                if(!id.matches(ID)||name.isEmpty()||"null".equals(name)||name.length()>240)continue;
                JSONObject image=row.optJSONObject("image");
                String cover="";
                if(image!=null){
                    JSONObject nested=image.optJSONObject("cover");
                    if(nested!=null){
                        String path=nested.optString("path","").replace('\\','/');
                        if(path.startsWith("https://"))cover=path;
                        else if(path.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+"))
                            cover="https://bulbasaur.poke-black-and-white.net/covers/"+path;
                    }
                    if(cover.isEmpty())cover=image.optString("file","");
                    try{CatalogHttp.check(cover,this::imageHost);}
                    catch(IOException invalid){cover="";}
                }
                result.putIfAbsent(id,new Title(id(),id,name,WEB+"/title-detail/"+id,cover,""));
            }
            return new ArrayList<>(result.values());
        }catch(JSONException invalid){throw new Fault(R.string.source_error);}
    }

    public List<Episode> episodes(Title title)throws IOException{
        return episodes(title,Collections.emptyList());
    }
    public List<Episode> episodes(Title title,List<String> preferred)throws IOException{
        if(!id().equals(title.provider)||!title.id.matches(ID))throw new Fault(R.string.bad_url);
        // ID is strictly validated ASCII and cannot escape the JSON literal.
        String body="{\"title_id\":\""+title.id+"\"}";
        return chapterList(http.postJson(API+"/chapter/chapter-listing-by-title-id",body,this::apiHost),preferred);
    }

    List<Episode> chapterList(String body,List<String> preferred)throws IOException{
        try{
            JSONArray data=new JSONObject(body).getJSONArray("data");
            Map<String,Episode> unique=new LinkedHashMap<>();
            for(int i=0;i<data.length();i++){
                JSONObject row=data.getJSONObject(i);
                if(!"en".equalsIgnoreCase(row.optString("lang","")))continue;
                String id=row.optString("id","");
                if(!id.matches(ID))continue;
                String number;
                try{number=Names.normalizeNumber(row.optString("number",""));}
                catch(IllegalArgumentException invalid){continue;}
                if(number.isEmpty())continue;
                String name=row.optString("name","").trim();
                if(name.isEmpty()||"null".equals(name))name="Chapter "+number;
                JSONObject group=row.optJSONObject("group");
                String credit=group==null?"":group.optString("name","").trim();
                if("null".equals(credit)||credit.length()>200)credit="";
                String scan=group==null?"":group.optString("id","");
                if(!scan.matches(ID))scan=credit;
                unique.putIfAbsent(id,new Episode(id,number,name,WEB+"/chapter-detail/"+id,credit,false,scan));
            }
            List<Episode> sorted=new ArrayList<>(unique.values());
            sorted.sort(Comparator.comparing((Episode e)->new BigDecimal(e.number)).thenComparing(e->e.id));
            Map<String,List<Episode>> groups=new LinkedHashMap<>();
            for(Episode release:sorted)groups.computeIfAbsent(release.number,k->new ArrayList<>()).add(release);
            List<Episode> result=new ArrayList<>();
            for(List<Episode> releases:groups.values()){
                Episode chosen=releases.get(0);
                int rank=Integer.MAX_VALUE;
                for(Episode release:releases){
                    int index=preferred.indexOf(release.id);
                    if(index>=0&&index<rank){rank=index;chosen=release;}
                }
                result.add(chosen.withAlternatives(releases));
            }
            return result;
        }catch(JSONException invalid){throw new Fault(R.string.source_error);}
    }

    public List<String> pages(Episode episode)throws IOException{
        if(episode.external||!episode.id.matches(ID))throw new Fault(R.string.bad_url);
        return pageLinks(http.text(API+"/chapter-detail?chapter_id="+Uri.encode(episode.id),
            "application/json",this::apiHost));
    }
    List<String> pageLinks(String body)throws IOException{
        try{
            JSONArray pages=new JSONObject(body).getJSONObject("data").getJSONObject("chapter").getJSONArray("pages");
            if(pages.length()==0)throw new Fault(R.string.access_required);
            if(pages.length()>2000)throw new Fault(R.string.page_limit);
            List<String> result=new ArrayList<>();
            for(int i=0;i<pages.length();i++){
                Object raw=pages.opt(i);
                if(!(raw instanceof String)||((String)raw).isEmpty())throw new Fault(R.string.page_metadata_invalid);
                String image=(String)raw;
                CatalogHttp.check(image,this::imageHost);
                result.add(image);
            }
            return result;
        }catch(JSONException invalid){throw new Fault(R.string.source_error);}
    }
}
