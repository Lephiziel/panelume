package dev.panelume.reader;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.time.LocalDate;
import java.util.Collections;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.Assert.*;

/** Real Android framework checks, without network or personal library data. */
@RunWith(AndroidJUnit4.class)
public final class RuntimeRegressionTest {
    private static Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private static final class Fixture implements AutoCloseable {
        final Context context=context();
        final String name="runtime-"+UUID.randomUUID()+".db";
        final File root=new File(context.getFilesDir(),name+"-chapters");
        final ShelfDb shelf=new ShelfDb(context,name,root);
        @Override public void close() {
            shelf.close();
            context.deleteDatabase(name);
            // The test root contains registered chapter subdirectories. Never touch
            // the app's production chapter root.
            File[] directories=root.listFiles();
            if (directories!=null) for (File directory:directories) {
                if (directory.isDirectory()) ImportFiles.removeDirectory(directory);
                else directory.delete();
            }
            ImportFiles.removeDirectory(root);
        }
    }

    private static File cbz() throws IOException { return cbz(3); }

    private static File cbz(int pages) throws IOException {
        File file=File.createTempFile("runtime-", ".cbz",context().getCacheDir());
        try (ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(file))) {
            for (int i=0;i<pages;i++) {
                Bitmap bitmap=Bitmap.createBitmap(240,800+i*100,Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(i==0?Color.RED:i==1?Color.GREEN:Color.BLUE);
                try {
                    zip.putNextEntry(new ZipEntry(String.format(java.util.Locale.ROOT,"%02d.png",i+1)));
                    if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,zip)) throw new IOException("fixture image");
                    zip.closeEntry();
                } finally {bitmap.recycle();}
            }
        }
        return file;
    }

    private static File pdf() throws IOException {
        File file=File.createTempFile("runtime-", ".pdf",context().getCacheDir());
        PdfDocument document=new PdfDocument();
        try (FileOutputStream out=new FileOutputStream(file)) {
            for (int i=0;i<2;i++) {
                PdfDocument.Page page=document.startPage(new PdfDocument.PageInfo.Builder(300,600,i+1).create());
                page.getCanvas().drawColor(i==0?Color.RED:Color.BLUE);
                document.finishPage(page);
            }
            document.writeTo(out);
        } finally { document.close(); }
        return file;
    }

    private static ShelfDb.Chapter addCbz(Fixture fixture) throws Exception {
        File file=cbz();
        try {
            ImportFiles.Staged staged=ImportFiles.inspectArchive(file,"Runtime fixture.cbz");
            assertEquals(3,staged.pages);
            long series=ImportFiles.store(fixture.shelf,staged,"Runtime fixture","1");
            return fixture.shelf.chapters(series).get(0);
        } finally {file.delete();}
    }

    private static void assertTile(MangaDocument document,int page,int expectedColor) throws IOException {
        Bitmap tile=document.tile(page,120,0,100);
        try {
            assertEquals(120,tile.getWidth());
            assertEquals(100,tile.getHeight());
            int actual=tile.getPixel(60,50);
            assertTrue(Math.abs(Color.red(actual)-Color.red(expectedColor))<12);
            assertTrue(Math.abs(Color.green(actual)-Color.green(expectedColor))<12);
            assertTrue(Math.abs(Color.blue(actual)-Color.blue(expectedColor))<12);
        } finally {tile.recycle();}
    }

    private static void assertPosition(ShelfDb shelf,ShelfDb.Chapter chapter) {
        Bookmark.Position position=Bookmark.read(chapter.bookmark(shelf.root));
        assertEquals(1,position.page);
        assertEquals(.25,position.fraction,.00001);
        assertEquals(42,position.percent);
        assertEquals(1.25,position.frontier,.00001);
        assertTrue(chapter.done);
        assertEquals(1700L,chapter.ms);
    }

    private static final CatalogSource.Title CATALOG = new CatalogSource.Title(
        "xkcd","runtime-fixture","Runtime catalogue","https://xkcd.com/","","");
    private static final CatalogSource.Episode EPISODE = new CatalogSource.Episode(
        "1","1","Chapter 1","https://xkcd.com/1/","",false);

    private static long saveCatalogue(ShelfDb shelf, int pages) throws Exception {
        File file=cbz(pages);
        try {
            ImportFiles.Staged staged=ImportFiles.inspectArchive(file,"Runtime catalogue.cbz");
            assertEquals(pages,staged.pages);
            CatalogQueue queue=new CatalogQueue(shelf);
            queue.enqueue(CATALOG,Collections.singletonList(EPISODE),false);
            CatalogQueue.Job job=queue.next(false);
            assertNotNull(job);
            return ImportFiles.store(shelf,staged,dir -> queue.save(job,staged,dir));
        } finally {file.delete();}
    }

    @Test public void evictedCatalogueSurvivesPortableRestoreAndRedownload() throws Exception {
        try(Fixture source=new Fixture(); Fixture target=new Fixture()) {
            long id=saveCatalogue(source.shelf,3);
            ShelfDb.Chapter chapter=source.shelf.chapter(id);
            Bookmark position=new Bookmark(chapter.bookmark(source.root));
            position.save(1,.25,42,1.25);
            position.flush();
            source.shelf.opened(id);
            source.shelf.finish(id);
            source.shelf.addTime(id,Collections.singletonMap(LocalDate.of(2026,11,28),1700L));
            ShelfDb.Chapter local=addCbz(source);
            long archiveBytes=chapter.file(source.root).length();
            OfflineStorage.Report before=OfflineStorage.scan(source.shelf);
            assertEquals(2,before.ready);
            assertEquals(archiveBytes,before.reclaimable);
            OfflineStorage.Candidate selected=null;
            for (OfflineStorage.Entry entry:before.series)
                for (OfflineStorage.Candidate candidate:entry.candidates)
                    if(candidate.id==id) selected=candidate;
            assertNotNull(selected);
            assertNotNull(source.shelf.acquireReader(id));
            try {
                assertEquals(1,OfflineStorage.evict(source.shelf,Collections.singletonList(selected)).failed);
                assertTrue(chapter.available(source.root));
            } finally {source.shelf.releaseReader(id);}
            OfflineStorage.Result removed=OfflineStorage.evict(source.shelf,Collections.singletonList(selected));
            assertEquals(1,removed.removed);
            assertEquals(archiveBytes,removed.bytes);
            assertFalse(chapter.available(source.root));
            assertPosition(source.shelf,source.shelf.chapter(id));
            assertTrue(local.available(source.root));
            ByteArrayOutputStream output=new ByteArrayOutputStream();
            LibraryBackup.write(context(),source.shelf,output);
            byte[] zip=output.toByteArray();
            LibraryBackup.Preview preview=LibraryBackup.preview(new ByteArrayInputStream(zip));
            assertEquals(2,preview.chapters);
            assertEquals(1,preview.missing);
            LibraryBackup.restore(target.shelf,new ByteArrayInputStream(zip),preview);
            ShelfDb.Chapter restored=target.shelf.chapter(id);
            assertNotNull(restored);
            assertFalse(restored.available(target.root));
            assertTrue(target.shelf.cover(restored.directory).isFile());
            assertPosition(target.shelf,restored);
            assertTrue(target.shelf.chapter(local.id).available(target.root));
            try {
                saveCatalogue(target.shelf,2);
                fail("Changed page count accepted");
            } catch(Fault expected) {assertEquals(R.string.offline_chapter_changed,expected.message);}
            assertPosition(target.shelf,target.shelf.chapter(id));
            assertFalse(target.shelf.chapter(id).available(target.root));
            CatalogQueue queue=new CatalogQueue(target.shelf);
            CatalogQueue.Job interrupted=queue.jobs(restored.seriesId).get(0);
            queue.cancel(interrupted.id);
            assertEquals(id,saveCatalogue(target.shelf,3));
            ShelfDb.Chapter downloaded=target.shelf.chapter(id);
            assertPosition(target.shelf,downloaded);
            assertTrue(downloaded.available(target.root));
            assertEquals(1,target.shelf.chapters(restored.seriesId).size());
            assertTrue(queue.jobs(restored.seriesId).isEmpty());
            try(MangaDocument document=MangaDocument.openRegistered(downloaded.file(target.root),
                    downloaded.format,downloaded.digest,downloaded.pages)) {
                assertTile(document,1,Color.GREEN);
            }
            assertTrue(target.shelf.chapter(local.id).available(target.root));
        }
    }

    // Frozen v1/v2 SQL copied from the released source, not the current migration helper.
    private static void legacyV1(android.database.sqlite.SQLiteDatabase db) {
        db.execSQL("CREATE TABLE series(id INTEGER PRIMARY KEY, title TEXT NOT NULL, key TEXT NOT NULL UNIQUE)");
        db.execSQL("CREATE TABLE aliases(key TEXT PRIMARY KEY, series_id INTEGER NOT NULL REFERENCES series(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE chapters(id INTEGER PRIMARY KEY, series_id INTEGER NOT NULL REFERENCES series(id),"
            + " number REAL, number_text TEXT NOT NULL, source TEXT NOT NULL, directory TEXT NOT NULL UNIQUE,"
            + " digest TEXT NOT NULL, format TEXT NOT NULL, pages INTEGER NOT NULL, opened INTEGER NOT NULL DEFAULT 0,"
            + " done INTEGER NOT NULL DEFAULT 0, UNIQUE(series_id,digest))");
        db.execSQL("CREATE INDEX chapter_order ON chapters(series_id,number,id)");
        db.execSQL("CREATE INDEX chapter_opened ON chapters(opened)");
        db.execSQL("CREATE TABLE reading_day(chapter_id INTEGER NOT NULL REFERENCES chapters(id) ON DELETE CASCADE,"
            + " day TEXT NOT NULL, ms INTEGER NOT NULL CHECK(ms>=0), PRIMARY KEY(chapter_id,day))");
        db.execSQL("CREATE INDEX reading_by_day ON reading_day(day)");
    }

    private static void legacyV2(android.database.sqlite.SQLiteDatabase db) {
        for (String column : new String[]{"catalog_provider", "catalog_id", "catalog_url", "catalog_cover", "catalog_description"}) {
            db.execSQL("ALTER TABLE series ADD COLUMN " + column + " TEXT NOT NULL DEFAULT ''");
        }
        for (String column : new String[]{"catalog_id", "caption", "credit"}) {
            db.execSQL("ALTER TABLE chapters ADD COLUMN " + column + " TEXT NOT NULL DEFAULT ''");
        }
        db.execSQL("CREATE UNIQUE INDEX catalog_episode ON chapters(series_id,catalog_id) WHERE catalog_id<>''");
        db.execSQL("CREATE TABLE downloads(id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + "series_id INTEGER NOT NULL REFERENCES series(id) ON DELETE CASCADE,"
            + "episode_id TEXT NOT NULL,number TEXT NOT NULL,caption TEXT NOT NULL,url TEXT NOT NULL,credit TEXT NOT NULL,"
            + "bulk INTEGER NOT NULL,state INTEGER NOT NULL DEFAULT 0,current_page INTEGER NOT NULL DEFAULT 0,"
            + "total_pages INTEGER NOT NULL DEFAULT 0,error TEXT NOT NULL DEFAULT '',UNIQUE(series_id,episode_id))");
    }

    @Test public void migrateV1LibraryWithRealArchive() throws Exception {checkLegacyUpgrade(1);}
    @Test public void migrateV2LibraryAndPersistentQueue() throws Exception {checkLegacyUpgrade(2);}

    private static void checkLegacyUpgrade(int version) throws Exception {
        try(Fixture fixture=new Fixture()) {
            File archive=cbz();
            try {
                ImportFiles.Staged staged=ImportFiles.inspectArchive(archive,"Legacy.cbz");
                File folder=new File(fixture.root,"12345678-1234-4321-8765-123456789abc");
                assertTrue(folder.mkdirs());
                File content=new File(folder,"chapter.cbz");
                java.nio.file.Files.copy(archive.toPath(),content.toPath());
                try(FileOutputStream cover=new FileOutputStream(new File(folder,"cover.jpg"))) {
                    cover.write(staged.thumbnail);
                }
                Bookmark position=new Bookmark(new File(folder,"position"));
                position.save(1,.25,42,1.25);
                position.flush();
                File database=fixture.context.getDatabasePath(fixture.name);
                database.getParentFile().mkdirs();
                try(android.database.sqlite.SQLiteDatabase db=android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(database,null)) {
                    db.setForeignKeyConstraintsEnabled(true);
                    legacyV1(db);
                    if(version==2) legacyV2(db);
                    db.execSQL("INSERT INTO series(id,title,key) VALUES(1,'Legacy','legacy')");
                    db.execSQL("INSERT INTO aliases(key,series_id) VALUES('legacy alias',1)");
                    db.execSQL("INSERT INTO chapters(id,series_id,number,number_text,source,directory,digest,format,pages,opened,done)"
                        +" VALUES(7,1,1,'1','Legacy.cbz','12345678-1234-4321-8765-123456789abc',?,'cbz',3,123,1)",new Object[]{staged.digest});
                    db.execSQL("INSERT INTO reading_day(chapter_id,day,ms) VALUES(7,'2026-11-28',1700)");
                    if(version==2) {
                        db.execSQL("INSERT INTO series(id,title,key,catalog_provider,catalog_id,catalog_url) VALUES(2,'Catalogue','@catalog/xkcd:runtime-fixture','xkcd','runtime-fixture','https://xkcd.com/')");
                        db.execSQL("INSERT INTO downloads(id,series_id,episode_id,number,caption,url,credit,bulk,state,current_page,total_pages,error)"
                            +" VALUES(11,2,'2','2','Chapter 2','https://xkcd.com/2/','',0,2,0,0,'access')");
                        db.execSQL("INSERT INTO downloads(id,series_id,episode_id,number,caption,url,credit,bulk,state,current_page,total_pages,error)"
                            +" VALUES(12,2,'3','3','Chapter 3','https://xkcd.com/3/','',1,1,2,3,'')");
                    }
                    db.setVersion(version);
                }
                assertEquals(3,fixture.shelf.getWritableDatabase().getVersion());
                ShelfDb.Chapter chapter=fixture.shelf.chapter(7);
                assertNotNull(chapter);
                assertEquals(123L,chapter.opened);
                assertEquals(staged.digest,chapter.digest);
                assertTrue("Migrated archive must remain available",chapter.available(fixture.root));
                assertPosition(fixture.shelf,chapter);
                assertEquals("Legacy",fixture.shelf.suggestedTitle("legacy alias"));
                try(MangaDocument document=MangaDocument.openRegistered(chapter.file(fixture.root),chapter.format,chapter.digest,chapter.pages)) {
                    assertTile(document,1,Color.GREEN);
                }
                CatalogQueue queue=new CatalogQueue(fixture.shelf);
                if(version==2) {
                    assertEquals(2,queue.jobs(2).size());
                    queue.resetRunning();
                    assertNull(queue.next(false));
                    for(CatalogQueue.Job job:queue.jobs(2)) {
                        assertEquals("",job.diagnostic);
                        if(job.id==11) {
                            assertEquals(CatalogQueue.FAILED,job.state);
                            assertEquals(CatalogQueue.ACCESS,job.error);
                        } else {
                            assertEquals(12L,job.id);
                            assertEquals(CatalogQueue.QUEUED,job.state);
                            assertEquals(0,job.current);
                            assertTrue(job.bulk);
                        }
                    }
                    CatalogQueue.Job job=queue.next(true);
                    assertNotNull(job);
                    assertEquals(12L,job.id);
                    queue.fail(job.id,CatalogQueue.FILE,"v1|page|2|0|bad_image");
                    fixture.shelf.close();
                    try(ShelfDb reopened=new ShelfDb(fixture.context,fixture.name,fixture.root)) {
                        assertPosition(reopened,reopened.chapter(7));
                        boolean found=false;
                        for(CatalogQueue.Job failed:new CatalogQueue(reopened).jobs(2)) {
                            if(failed.id==12) {
                                assertEquals("v1|page|2|0|bad_image",failed.diagnostic);
                                found=true;
                            }
                        }
                        assertTrue(found);
                    }
                } else {
                    long series=queue.enqueue(CATALOG,Collections.singletonList(EPISODE),false);
                    assertEquals(1,queue.jobs(series).size());
                    assertNotNull(queue.next(false));
                }
            } finally {archive.delete();}
        }
    }

    @Test public void atsumaruVerticalSlicesRetainArraySequenceThroughArchiveAndTiles() throws Exception {
        // Deliberately non-monotonic, repeated and missing number fields.
        String body="{\"readChapter\":{\"pages\":[{\"number\":19,\"image\":\"first.png\"},"
            +"{\"number\":2,\"image\":\"second.png\"},{\"number\":19,\"image\":\"third.png\"},"
            +"{\"image\":\"fourth.png\"}]}}";
        java.util.List<String> urls=new AtsumaruSource(new CatalogHttp()).pageLinks(body);
        assertEquals(4,urls.size());
        File file=File.createTempFile("atsu-sequence-",".cbz",context().getCacheDir());
        try {
            // Same numeric filename convention as DownloadService. Each simulated
            // image has distinct colors at the top and bottom; test both ends.
            try(ZipOutputStream zip=new ZipOutputStream(new FileOutputStream(file))) {
                for(int i=0;i<urls.size();i++) {
                    String url=urls.get(i);
                    int c=url.endsWith("first.png")?Color.RED:url.endsWith("second.png")?Color.GREEN:
                        url.endsWith("third.png")?Color.BLUE:Color.YELLOW;
                    Bitmap bitmap=Bitmap.createBitmap(240,800,Bitmap.Config.ARGB_8888);
                    try {
                        bitmap.eraseColor(c);
                        android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);
                        android.graphics.Paint paint=new android.graphics.Paint();
                        paint.setColor(Color.MAGENTA);
                        canvas.drawRect(0,640,240,800,paint);
                        zip.putNextEntry(new ZipEntry(String.format(java.util.Locale.ROOT,"%05d.png",i+1)));
                        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,zip));
                        zip.closeEntry();
                    } finally {bitmap.recycle();}
                }
            }
            try(MangaDocument doc=MangaDocument.open(file,"cbz")) {
                assertEquals(4,doc.pages.length);
                int[] expected={Color.RED,Color.GREEN,Color.BLUE,Color.YELLOW};
                for(int i=0;i<expected.length;i++) {
                    assertTile(doc,i,expected[i]);
                    Bitmap bottom=doc.tile(i,120,320,80);
                    try {assertEquals(Color.MAGENTA,bottom.getPixel(60,40));}
                    finally {bottom.recycle();}
                }
                // Revisit a non-adjacent page after decoder switches.
                assertTile(doc,0,Color.RED);
                assertTile(doc,2,Color.BLUE);
            }
        } finally {file.delete();}
    }

    @Test public void actualCbzRenderAndPersistentIndex() throws Exception {
        try(Fixture fixture=new Fixture()) {
            ShelfDb.Chapter chapter=addCbz(fixture);
            File file=chapter.file(fixture.root);
            try(MangaDocument document=MangaDocument.openRegistered(file,"cbz",chapter.digest,chapter.pages)) {
                assertEquals(3,document.pages.length);
                assertEquals(900,document.pages[1].height);
                assertTile(document,0,Color.RED);
                assertTile(document,1,Color.GREEN);
            }
            assertTrue(PageIndex.sidecar(file).isFile());
            try(RandomAccessFile index=new RandomAccessFile(PageIndex.sidecar(file),"rw")) {index.setLength(9);}
            try(MangaDocument document=MangaDocument.openRegistered(file,"cbz",chapter.digest,chapter.pages)) {
                assertEquals(3,document.pages.length);
                assertTile(document,2,Color.BLUE);
            }
            assertTrue(PageIndex.sidecar(file).length()>9);
        }
    }

    @Test public void actualPdfRenderAndIndex() throws Exception {
        File file=pdf();
        File folder=new File(context().getCacheDir(),"runtime-pdf-"+UUID.randomUUID());
        assertTrue(folder.mkdir());
        File privatePdf=new File(folder,"chapter.pdf");
        try {
            assertTrue(file.renameTo(privatePdf));
            String digest=LibraryBackup.hash(java.nio.file.Files.readAllBytes(privatePdf.toPath()));
            for(int i=0;i<2;i++) try(MangaDocument document=MangaDocument.openRegistered(privatePdf,"pdf",digest,2)) {
                assertEquals(2,document.pages.length);
                assertEquals(300,document.pages[0].width);
                assertTile(document,0,Color.RED);
                assertTile(document,1,Color.BLUE);
            }
            assertTrue(PageIndex.sidecar(privatePdf).isFile());
        } finally {file.delete();ImportFiles.removeDirectory(folder);}
    }

    @Test public void portableRestoreRealArchiveAndProgress() throws Exception {
        try(Fixture source=new Fixture();Fixture target=new Fixture();Fixture damaged=new Fixture()) {
            ShelfDb.Chapter chapter=addCbz(source);
            Bookmark position=new Bookmark(chapter.bookmark(source.root));
            position.save(1,.25,42,1.25);
            position.flush();
            source.shelf.opened(chapter.id);
            source.shelf.finish(chapter.id);
            source.shelf.addTime(chapter.id,Collections.singletonMap(LocalDate.of(2026,11,28),1700L));
            ByteArrayOutputStream output=new ByteArrayOutputStream();
            LibraryBackup.write(context(),source.shelf,output);
            byte[] zip=output.toByteArray();
            LibraryBackup.Preview preview=LibraryBackup.preview(new ByteArrayInputStream(zip));
            assertEquals(1,preview.chapters);
            assertEquals(0,preview.missing);
            LibraryBackup.restore(target.shelf,new ByteArrayInputStream(zip),preview);
            ShelfDb.Chapter restored=target.shelf.chapter(chapter.id);
            assertNotNull(restored);
            assertEquals(chapter.digest,restored.digest);
            assertPosition(target.shelf,restored);
            try(MangaDocument document=MangaDocument.openRegistered(restored.file(target.root),"cbz",restored.digest,restored.pages)) {
                assertTile(document,1,Color.GREEN);
            }
            try {
                LibraryBackup.restore(target.shelf,new ByteArrayInputStream(zip),preview);
                fail("Duplicate restore accepted");
            } catch(IOException expected) {}
            assertPosition(target.shelf,target.shelf.chapter(chapter.id));
            try {
                LibraryBackup.restore(damaged.shelf,new ByteArrayInputStream(java.util.Arrays.copyOf(zip,zip.length/2)),preview);
                fail("Truncated backup accepted");
            } catch(IOException expected) {}
            assertTrue(LibraryBackup.empty(damaged.shelf));
        }
    }
}
