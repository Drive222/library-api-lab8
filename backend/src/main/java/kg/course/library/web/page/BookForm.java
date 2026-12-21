package kg.course.library.web.page;

import jakarta.validation.constraints.*;
import java.util.List;

public class BookForm {
    @NotBlank @Size(max=13) private String isbn;
    @NotBlank @Size(max=255) private String title;
    @NotBlank private String authors;
    @NotNull @Min(1450) @Max(2100) private Integer year;
    @NotNull @Min(1) private Integer copies;
    public String getIsbn(){return isbn;} public void setIsbn(String v){isbn=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getAuthors(){return authors;} public void setAuthors(String v){authors=v;}
    public Integer getYear(){return year;} public void setYear(Integer v){year=v;}
    public Integer getCopies(){return copies;} public void setCopies(Integer v){copies=v;}
}
