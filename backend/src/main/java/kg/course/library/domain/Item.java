package kg.course.library.domain;

public abstract class Item implements Describable {

    private final String title;
    private final int year;

    public Item(String title, int year) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Название не должно быть пустым");
        }
        if (year < 1450 || year > 2100) {
            throw new IllegalArgumentException("Год издания должен быть в диапазоне 1450–2100: " + year);
        }
        this.title = title.trim();
        this.year = year;
    }

    public abstract int loanDays();

    @Override
    public String describe() {
        return title + " (" + year + "), выдаётся на " + loanDays() + " дн.";
    }

    public String getTitle() {
        return title;
    }

    public int getYear() {
        return year;
    }
}