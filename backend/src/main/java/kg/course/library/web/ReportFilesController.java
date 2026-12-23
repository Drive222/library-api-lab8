package kg.course.library.web;
import kg.course.library.service.OverdueReportScheduler;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import java.nio.file.*; import java.util.*; import java.io.IOException; import java.net.URLDecoder; import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
@RestController @RequestMapping("/api/reports/files")
public class ReportFilesController {
 private final OverdueReportScheduler scheduler;
 public ReportFilesController(OverdueReportScheduler s){scheduler=s;}
 @PostMapping public Map<String,String> generate()throws IOException{
  Path file=scheduler.write(LocalDate.now());
  return Map.of("filename",file.getFileName().toString());
 }
 @GetMapping public List<String> list()throws IOException{
  try(var stream=Files.list(scheduler.dir())){return stream.filter(Files::isRegularFile).map(p->p.getFileName().toString()).sorted().toList();}
 }
 @GetMapping("/{name}") public ResponseEntity<byte[]> download(@PathVariable String name)throws IOException{
  Path base=scheduler.dir().toAbsolutePath().normalize();
  String decodedName = URLDecoder.decode(name, StandardCharsets.UTF_8);
  Path target=base.resolve(decodedName).normalize();
  if(!target.startsWith(base))throw new IllegalArgumentException("Недопустимый путь к файлу");
  if(!Files.isRegularFile(target))return ResponseEntity.notFound().build();
  return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+target.getFileName()+"\"")
   .contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(target));
 }
}
