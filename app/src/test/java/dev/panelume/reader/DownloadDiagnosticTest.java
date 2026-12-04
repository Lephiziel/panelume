package dev.panelume.reader;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.util.Collections;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class DownloadDiagnosticTest {
    private static final CatalogSource.Title TITLE=new CatalogSource.Title("atsumaru","fixture","Fixture","https://atsu.moe/","","");
    private static final CatalogSource.Episode EP=new CatalogSource.Episode("fixture/release","3","Chapter 3","https://atsu.moe/read/fixture/release?secret=hidden","",false);

    @Test public void httpAndPageStageArePreservedWithoutExceptionText() throws Exception {
        DownloadDiagnostic.Attempt attempt=new DownloadDiagnostic.Attempt();
        assertEquals("v1|metadata|0|403|http",attempt.failure(Fault.http(403)));
        assertEquals(R.string.access_required,Fault.http(403).message);
        assertEquals(R.string.source_limit,Fault.http(429).message);
        assertEquals("v1|metadata|0|0|page_metadata",attempt.failure(new Fault(R.string.page_metadata_invalid)));
        attempt.at("page",7);
        assertEquals("v1|page|7|0|bad_image",attempt.failure(new Fault(R.string.bad_image)));
        assertEquals("v1|page|7|0|io",attempt.failure(new java.io.IOException("https://secret.example/private")));
        assertFalse(DownloadDiagnostic.valid("v1|page|7|0|https://secret.example"));
    }

    @Test public void detailsPersistAndRetryPolicyRemainsUnchanged() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        try(TestShelf fixture=new TestShelf(c)) {
            CatalogQueue q=new CatalogQueue(fixture.shelf);
            long series=q.enqueue(TITLE,Collections.singletonList(EP),false);
            CatalogQueue.Job job=q.next(false);
            q.fail(job.id,CatalogQueue.ACCESS,"v1|metadata|0|403|http");
            CatalogQueue.Job failed=q.jobs(series).get(0);
            assertEquals(CatalogQueue.ACCESS,failed.error);
            assertEquals("v1|metadata|0|403|http",failed.diagnostic);
            String report=DownloadDiagnostic.report(c,failed);
            assertTrue(report.contains("release=fixture/release"));
            assertFalse(report.contains("secret"));
            q.retry(job.id);
            assertEquals(CatalogQueue.FAILED,q.jobs(series).get(0).state);
            q.cancel(job.id);
            q.enqueue(TITLE,Collections.singletonList(EP),false);
            job=q.next(false);
            q.fail(job.id,CatalogQueue.FILE,"v1|page|2|0|bad_image");
            q.retry(job.id);
            assertEquals("",q.jobs(series).get(0).diagnostic);
            assertNotNull(q.next(false));
        }
    }

    @Test public void upgradeFromV2PreservesExistingQueue() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        String name="migration-"+UUID.randomUUID()+".db";
        File file=c.getDatabasePath(name);
        file.getParentFile().mkdirs();
        try {
            try(SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(file,null)) {
                db.execSQL("CREATE TABLE series(id INTEGER PRIMARY KEY,title TEXT NOT NULL,key TEXT NOT NULL UNIQUE)");
                db.execSQL("CREATE TABLE chapters(id INTEGER PRIMARY KEY,series_id INTEGER NOT NULL REFERENCES series(id))");
                CatalogQueue.createSchema(db);
                db.execSQL("INSERT INTO series(id,title,key,catalog_provider,catalog_id) VALUES(1,'Fixture','@catalog/atsumaru:fixture','atsumaru','fixture')");
                db.execSQL("INSERT INTO downloads(series_id,episode_id,number,caption,url,credit,bulk,state,error) VALUES(1,'fixture/release','3','Chapter 3','','',0,2,'access')");
                db.setVersion(2);
            }
            try(ShelfDb shelf=new ShelfDb(c,name,new File(c.getCacheDir(),"unused-"+UUID.randomUUID()))) {
                CatalogQueue q=new CatalogQueue(shelf);
                CatalogQueue.Job job=q.jobs(1).get(0);
                assertEquals(3,shelf.getReadableDatabase().getVersion());
                assertEquals("fixture/release",job.episode.id);
                assertEquals(CatalogQueue.ACCESS,job.error);
                assertEquals("",job.diagnostic);
                assertEquals(CatalogQueue.FAILED,job.state);
            }
        } finally {c.deleteDatabase(name);}
    }
}
