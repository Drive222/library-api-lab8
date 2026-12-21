package kg.course.library.service;

import kg.course.library.domain.Isbn;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class CoverThumbnailServiceTest {
    @TempDir Path tempDir;

    @Test void createsThumbnailWithWidth200() throws Exception {
        String isbn = new Isbn("9785446109149").value();
        CoverStorageService storage = new CoverStorageService(tempDir.toString());
        BufferedImage original = new BufferedImage(400, 100, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(original, "png", bytes);
        storage.save(isbn, new MockMultipartFile("file", "cover.png", "image/png", bytes.toByteArray()));

        new CoverThumbnailService(storage).createSmall(isbn);
        BufferedImage small = ImageIO.read(storage.smallPath(isbn).toFile());
        assertEquals(200, small.getWidth());
        assertEquals(50, small.getHeight());
    }
}
