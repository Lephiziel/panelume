package dev.panelume.reader;

import android.content.Context;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/** Bounded, versioned diagnostic codes only. No exception messages, URLs, paths or credentials. */
final class DownloadDiagnostic {
    private DownloadDiagnostic() {}

    static boolean valid(String value) {
        if(value==null) return false;
        if(value.isEmpty()) return true;
        return value.length()<=100 && value.matches("v1\\|(metadata|page|archive|inspect|register)\\|[0-9]{1,4}\\|[0-9]{1,3}\\|(http|dns|timeout|connect|bad_image|image_limit|file_limit|source_response|page_metadata|empty|page_limit|unsafe_url|layout_changed|cancelled|io|internal)");
    }

    static final class Attempt {
        private String stage="metadata";
        private int page;
        void at(String stage,int page) {this.stage=stage;this.page=page;}
        String failure(Exception error) {
            int http=error instanceof Fault?((Fault)error).httpStatus:0;
            String reason="internal";
            if(http>0) reason="http";
            else if(error instanceof UnknownHostException) reason="dns";
            else if(error instanceof SocketTimeoutException) reason="timeout";
            else if(error instanceof ConnectException) reason="connect";
            else if(error instanceof Fault) {
                int message=((Fault)error).message;
                if(message==R.string.bad_image) reason="bad_image";
                else if(message==R.string.image_limit) reason="image_limit";
                else if(message==R.string.file_limit) reason="file_limit";
                else if(message==R.string.page_metadata_invalid) reason="page_metadata";
                else if(message==R.string.empty_chapter) reason="empty";
                else if(message==R.string.page_limit) reason="page_limit";
                else if(message==R.string.bad_url || message==R.string.bad_redirect || message==R.string.redirect_limit) reason="unsafe_url";
                else if(message==R.string.offline_chapter_changed) reason="layout_changed";
                else if(message==R.string.operation_cancelled) reason="cancelled";
                else reason="source_response";
            } else if(error instanceof IOException) reason="io";
            String value="v1|"+stage+"|"+page+"|"+http+"|"+reason;
            return valid(value)?value:"";
        }
    }

    static String label(Context context,String value) {
        if(!valid(value)||value.isEmpty()) return "";
        String[] parts=value.split("\\|");
        String stage;
        switch(parts[1]) {
            case "metadata":stage=context.getString(R.string.download_stage_metadata);break;
            case "page":stage=context.getString(R.string.download_stage_page,Integer.parseInt(parts[2]));break;
            case "archive":stage=context.getString(R.string.download_stage_archive);break;
            case "inspect":stage=context.getString(R.string.download_stage_inspect);break;
            default:stage=context.getString(R.string.download_stage_register);
        }
        String reason="page_metadata".equals(parts[4])?context.getString(R.string.page_metadata_invalid):parts[4];
        return stage+" · "+(!parts[3].equals("0")?"HTTP "+parts[3]:reason);
    }

    private static String safeId(String id) {
        return id!=null && id.matches("[A-Za-z0-9_./-]{1,180}")?id:"unavailable";
    }

    static String report(Context context,CatalogQueue.Job job) {
        return "Panelume download diagnostic v1\nandroid_api="+android.os.Build.VERSION.SDK_INT
            +"\nprovider="+safeId(job.title.provider)+"\nrelease="+safeId(job.episode.id)
            +"\nerror="+safeId(job.error)+"\ndiagnostic="+(valid(job.diagnostic)&&!job.diagnostic.isEmpty()?job.diagnostic:"unavailable");
    }
}
