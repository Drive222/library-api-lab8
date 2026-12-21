package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class CoverStorageServiceTest {
    @TempDir Path tempDir;

    @Test void acceptsPngAndJpegByMagicBytesAndReturnsContentType() throws Exception {
        CoverStorageService storage = new CoverStorageService(tempDir.toString());
        String isbn = new Isbn("9785446109149").value();
        byte[] png = {(byte)0x89, 0x50, 0x4e, 0x47, 0x01};
        storage.save(isbn, new MockMultipartFile("file", "cover.txt", "text/plain", png));
        assertEquals("image/png", storage.load(isbn, false).contentType());

        byte[] jpeg = {(byte)0xff, (byte)0xd8, (byte)0xff, 0x01};
        storage.save(isbn, new MockMultipartFile("file", "cover.png", "image/png", jpeg));
        assertEquals("image/jpeg", storage.load(isbn, false).contentType());
        assertTrue(Files.exists(tempDir.resolve(isbn + ".jpg")));
        assertFalse(Files.exists(tempDir.resolve(isbn + ".png")));
    }

    @Test void rejectsContentThatIsNotPngOrJpeg() throws Exception {
        CoverStorageService storage = new CoverStorageService(tempDir.toString());
        assertThrows(CoverStorageService.UnsupportedMediaTypeException.class,
                () -> storage.save("9785446109149", new MockMultipartFile("file", "cover.png", "image/png", new byte[]{1,2,3,4})));
    }
}
