package dev.panelume.reader;

import android.content.Context;

final class DownloadStatus {
    private DownloadStatus() {}

    static String label(Context context, CatalogQueue.Job job) {
        if (job.state == CatalogQueue.FAILED) {
            int message=R.string.download_failed;
            if (CatalogQueue.ACCESS.equals(job.error)) message=R.string.access_required;
            else if (CatalogQueue.LIMIT.equals(job.error)) message=R.string.source_limit;
            else if (CatalogQueue.NETWORK.equals(job.error)) message=R.string.network_error;
            else if (CatalogQueue.CHANGED.equals(job.error)) message=R.string.offline_chapter_changed;
            String detail=DownloadDiagnostic.label(context,job.diagnostic);
            return context.getString(message)+(detail.isEmpty()?"":" · "+detail);
        }
        if (job.state == CatalogQueue.RUNNING && DownloadService.active) {
            return job.total > 0 ? context.getString(R.string.download_progress, job.current, job.total)
                : context.getString(R.string.download_opening);
        }
        if (job.bulk && !DownloadService.allowBulk(context)) return context.getString(R.string.waiting_network);
        if (!job.bulk && DownloadService.active) return context.getString(R.string.download_priority_waiting);
        return context.getString(DownloadService.active ? R.string.download_waiting : R.string.download_paused);
    }
}
