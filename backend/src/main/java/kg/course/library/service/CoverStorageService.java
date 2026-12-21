package kg.course.library.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
@Service
public class CoverStorageService {
 private final Path root;
 private final Path fallbackRoot;
 public CoverStorageService(@Value("${app.storage.dir}") String dir) throws IOException {
  Path configured=Paths.get(dir);
  root=configured.toAbsolutePath().normalize();
  fallbackRoot=configured.isAbsolute()?root:Paths.get("backend").resolve(configured).toAbsolutePath().normalize();
  Files.createDirectories(root);
 }
 public record StoredCover(byte[] bytes, String contentType, String extension) {}
 public void save(String isbn, MultipartFile file) throws IOException {
  byte[] data=file.getBytes(); String ext=extension(data);
  if(ext==null) throw new UnsupportedMediaTypeException("Допускаются только PNG и JPEG");
  Path destination = root.resolve(isbn + "." + ext).normalize();
  if (!destination.startsWith(root)) throw new IllegalArgumentException("Недопустимый путь для обложки");
  Files.deleteIfExists(root.resolve(isbn + ("png".equals(ext) ? ".jpg" : ".png")));
  Files.deleteIfExists(root.resolve(isbn + "-small.jpg"));
  Files.write(destination,data);
 }
 public StoredCover load(String isbn, boolean small) throws IOException {
  StoredCover cover=loadFrom(root,isbn,small);
  if(cover!=null)return cover;
  return fallbackRoot.equals(root)?null:loadFrom(fallbackRoot,isbn,small);
 }
 private StoredCover loadFrom(Path directory,String isbn,boolean small)throws IOException{
  Path p=directory.resolve(isbn+(small?"-small":"")+".jpg");
  if(small && Files.exists(p)) return new StoredCover(Files.readAllBytes(p),"image/jpeg","jpg");
  Path png=directory.resolve(isbn+".png"), jpg=directory.resolve(isbn+".jpg");
  if(Files.exists(png)) return new StoredCover(Files.readAllBytes(png),"image/png","png");
  if(Files.exists(jpg)) return new StoredCover(Files.readAllBytes(jpg),"image/jpeg","jpg");
  return null;
 }
 public void delete(String isbn) throws IOException {
  Files.deleteIfExists(root.resolve(isbn+".png")); Files.deleteIfExists(root.resolve(isbn+".jpg"));
  Files.deleteIfExists(root.resolve(isbn+"-small.jpg"));
 }
 public Path originalPath(String isbn) {
  Path png=root.resolve(isbn+".png"); return Files.exists(png)?png:root.resolve(isbn+".jpg");
 }
 public Path smallPath(String isbn) { return root.resolve(isbn+"-small.jpg"); }
 private String extension(byte[] b) {
  if(b.length>=4 && b[0]==(byte)0x89 && b[1]==0x50 && b[2]==0x4e && b[3]==0x47) return "png";
  if(b.length>=3 && b[0]==(byte)0xff && b[1]==(byte)0xd8 && b[2]==(byte)0xff) return "jpg";
  return null;
 }
 public static class UnsupportedMediaTypeException extends RuntimeException { public UnsupportedMediaTypeException(String m){super(m);} }
}
