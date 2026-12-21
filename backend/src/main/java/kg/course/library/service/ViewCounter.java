package kg.course.library.service;
import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.Map;
@Component
public class ViewCounter {
 private final ConcurrentHashMap<String, LongAdder> views = new ConcurrentHashMap<>();
 public void increment(String isbn) { views.computeIfAbsent(isbn, k -> new LongAdder()).increment(); }
 public Map<String, Long> snapshot() {
  Map<String,Long> out=new java.util.TreeMap<>(); views.forEach((k,v)->out.put(k,v.sum())); return out;
 }
}
