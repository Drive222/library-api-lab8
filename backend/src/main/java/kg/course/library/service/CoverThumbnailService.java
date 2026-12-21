package kg.course.library.service;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async; import org.springframework.stereotype.Service;
import javax.imageio.ImageIO; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*;
@Service
public class CoverThumbnailService {
 private static final Logger log=LoggerFactory.getLogger(CoverThumbnailService.class);
 private final CoverStorageService storage;
 public CoverThumbnailService(CoverStorageService storage){this.storage=storage;}
 @Async("imageExecutor")
 public void createSmall(String isbn) {
  try {
   Path src=storage.originalPath(isbn); if(!Files.exists(src)) return;
   BufferedImage original=ImageIO.read(src.toFile()); if(original==null) throw new IllegalArgumentException("Файл не является изображением");
   int height=Math.max(1,(int)Math.round(original.getHeight()*200.0/original.getWidth()));
   BufferedImage resized=new BufferedImage(200,height,BufferedImage.TYPE_INT_RGB);
   Graphics2D g=resized.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
   g.drawImage(original,0,0,200,height,null); g.dispose();
   ImageIO.write(resized,"jpg",storage.smallPath(isbn).toFile());
  } catch(Exception e){log.error("Не удалось создать миниатюру обложки ISBN {}",isbn,e);}
 }
}
