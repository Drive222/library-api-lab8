package kg.course.library.web;
import kg.course.library.domain.Isbn; import kg.course.library.service.CoverStorageService; import kg.course.library.service.CoverThumbnailService;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
@RestController @RequestMapping("/api/books/{isbn}/cover")
public class CoverController {
 private final CoverStorageService storage; private final CoverThumbnailService thumbnails;
 public CoverController(CoverStorageService s,CoverThumbnailService t){storage=s;thumbnails=t;}
 @PutMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public ResponseEntity<Void> upload(@PathVariable String isbn,@RequestPart("file") MultipartFile file)throws IOException{
  String key=new Isbn(isbn).value(); storage.save(key,file); thumbnails.createSmall(key); return ResponseEntity.noContent().build();
 }
 @GetMapping
 public ResponseEntity<byte[]> get(@PathVariable String isbn,@RequestParam(required=false) String size)throws IOException{
  var cover=storage.load(new Isbn(isbn).value(),"small".equals(size));
  if(cover==null)return ResponseEntity.notFound().build();
  return ResponseEntity.ok().contentType(MediaType.parseMediaType(cover.contentType())).body(cover.bytes());
 }
 @DeleteMapping
 public ResponseEntity<Void> delete(@PathVariable String isbn)throws IOException{storage.delete(new Isbn(isbn).value());return ResponseEntity.noContent().build();}
}
