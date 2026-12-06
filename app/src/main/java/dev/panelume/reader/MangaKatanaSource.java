package dev.panelume.reader;

import android.net.Uri;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Public English catalogue. Reader data is parsed as literal strings, not executed. */
final class MangaKatanaSource implements CatalogSource {
    private static final String WEB="https://mangakatana.com";
    private static final String SLUG="[a-z0-9][a-z0-9_-]{0,180}\\.[0-9]{1,12}";
    private static final Pattern TITLE=Pattern.compile("/manga/("+SLUG+")/?");
    private static final Pattern CHAPTER=Pattern.compile("/manga/("+SLUG+")/c([0-9]{1,7}(?:\\.[0-9]{1,4})?)/?");
    private static final Pattern SCRIPT=Pattern.compile("(?is)<script\\b[^>]*>(.*?)</script\\s*>");
    private static final Pattern READER=Pattern.compile("['\"]data-src['\"]\\s*,\\s*([A-Za-z_$][A-Za-z0-9_$]{0,63})\\b");
    private static final Pattern LITERAL=Pattern.compile("\\s*(['\"])(https://[^\\s'\"\\\\<>]+)\\1\\s*");
    private final CatalogHttp http;

    MangaKatanaSource(CatalogHttp http){this.http=http;}
    public String id(){return "mangakatana";}
    public String name(){return "MangaKatana";}
    public boolean accepts(String host){return host.equals("mangakatana.com")||host.equals("www.mangakatana.com");}
    public boolean imageHost(String host){return accepts(host)||host.endsWith(".mangakatana.com");}
    public String imageReferer(Episode episode){return WEB+"/";}

    private String path(String value){
        try{return CatalogHttp.check(CatalogHttp.resolve(WEB,value),this::accepts).getPath();}
        catch(IOException invalid){return "";}
    }

    private String cover(String value){
        String address=CatalogHttp.resolve(WEB,value);
        try{CatalogHttp.check(address,this::imageHost);return address;}
        catch(IOException invalid){return "";}
    }

    public List<Title> search(String query)throws IOException{
        if(query.startsWith("https://")){
            Matcher match=TITLE.matcher(path(query));
            if(!match.matches())return Collections.emptyList();
            return searchResults(http.text(WEB+"/manga/"+match.group(1),"text/html",this::accepts));
        }
        return searchResults(http.text(WEB+"/?search="+Uri.encode(query)+"&search_by=m_name","text/html",this::accepts));
    }

    List<Title> searchResults(String html)throws IOException{
        WebtoonMarkup doc=new WebtoonMarkup(html);
        Map<String,Title> result=new LinkedHashMap<>();
        WebtoonMarkup.Node list=doc.firstId("book_list");
        if(list!=null){
            for(WebtoonMarkup.Node link:doc.nodes){
                if(!"a".equals(link.tag)||!link.within(list)||link.parent==null||!"h3".equals(link.parent.tag))continue;
                Matcher match=TITLE.matcher(path(link.attr("href")));
                String name=doc.text(link);
                if(!match.matches()||name.isEmpty()||name.length()>240)continue;
                WebtoonMarkup.Node item=link.parent;
                while(item!=null&&!item.hasClass("item"))item=item.parent;
                String poster="";
                if(item!=null)for(WebtoonMarkup.Node n:doc.nodes){
                    if(!"img".equals(n.tag)||!n.within(item))continue;
                    poster=cover(n.attr("data-src").isEmpty()?n.attr("src"):n.attr("data-src"));
                    break;
                }
                String id=match.group(1);
                result.putIfAbsent(id,new Title(id(),id,name,WEB+"/manga/"+id,poster,""));
                if(result.size()>=60)break;
            }
            return new ArrayList<>(result.values());
        }
        // Single-result redirects expose a canonical series URL and heading.
        String address="";
        WebtoonMarkup.Node meta=doc.firstMeta("og:url");
        if(meta!=null)address=meta.attr("content");
        for(WebtoonMarkup.Node node:doc.nodes)
            if("link".equals(node.tag)&&"canonical".equals(node.attr("rel")))address=node.attr("href");
        Matcher match=TITLE.matcher(path(address));
        String title=doc.text(doc.firstClass("heading"));
        if(match.matches()&&!title.isEmpty()){
            WebtoonMarkup.Node poster=doc.firstMeta("og:image");
            String id=match.group(1);
            return Collections.singletonList(new Title(id(),id,title,WEB+"/manga/"+id,
                poster==null?"":cover(poster.attr("content")),""));
        }
        throw new Fault(R.string.source_error);
    }

    public List<Episode> episodes(Title title)throws IOException{
        if(!id().equals(title.provider)||!title.id.matches(SLUG))throw new Fault(R.string.bad_url);
        return chapterList(http.text(WEB+"/manga/"+title.id,"text/html",this::accepts),title.id);
    }

    List<Episode> chapterList(String html,String series)throws IOException{
        WebtoonMarkup doc=new WebtoonMarkup(html);
        Map<String,Episode> result=new LinkedHashMap<>();
        for(WebtoonMarkup.Node link:doc.nodes){
            if(!"a".equals(link.tag))continue;
            Matcher match=CHAPTER.matcher(path(link.attr("href")));
            if(!match.matches()||!series.equals(match.group(1)))continue;
            String number=Names.normalizeNumber(match.group(2));
            String key=series+"/c"+match.group(2);
            result.putIfAbsent(key,new Episode(key,number,doc.text(link),WEB+"/manga/"+key,"",false));
        }
        if(result.isEmpty())throw new Fault(R.string.source_error);
        List<Episode> sorted=new ArrayList<>(result.values());
        sorted.sort(Comparator.comparing(e->new BigDecimal(e.number)));
        return sorted;
    }

    public List<String> pages(Episode episode)throws IOException{
        if(episode.external||!CHAPTER.matcher("/manga/"+episode.id).matches())throw new Fault(R.string.bad_url);
        return pageLinks(http.text(WEB+"/manga/"+episode.id,"text/html",this::accepts));
    }

    List<String> pageLinks(String html)throws IOException{
        Matcher scripts=SCRIPT.matcher(html);
        while(scripts.find()){
            String script=scripts.group(1);
            Matcher reader=READER.matcher(script);
            if(!reader.find())continue;
            String variable=reader.group(1);
            Matcher array=Pattern.compile("\\b(?:var|let|const)\\s+"+Pattern.quote(variable)
                +"\\s*=\\s*\\[([^\\[\\]]*)\\]\\s*;").matcher(script);
            if(!array.find())throw new Fault(R.string.source_error);
            String data=array.group(1);
            List<String> result=new ArrayList<>();
            Matcher value=LITERAL.matcher(data);
            int position=0;
            while(position<data.length()){
                value.region(position,data.length());
                if(!value.lookingAt())throw new Fault(R.string.page_metadata_invalid);
                String url=value.group(2);
                CatalogHttp.check(url,this::imageHost);
                result.add(url);
                if(result.size()>2000)throw new Fault(R.string.page_limit);
                position=value.end();
                if(position==data.length())break;
                if(data.charAt(position)!=',')throw new Fault(R.string.page_metadata_invalid);
                position++;
                if(data.substring(position).trim().isEmpty())break;
            }
            if(result.isEmpty())throw new Fault(R.string.empty_chapter);
            return result;
        }
        throw new Fault(R.string.access_required);
    }
}
