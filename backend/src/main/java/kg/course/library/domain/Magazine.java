package kg.course.library.domain;
public class Magazine extends Item {

    private final int issue;

    public Magazine(String title, int year, int issue) {
        super(title, year);
        if (issue < 1) {
            throw new IllegalArgumentException("Номер выпуска должен быть не меньше 1: " + issue);
        }
        this.issue = issue;
    }

    @Override
    public int loanDays() {
        return 3;
    }

    @Override
    public String describe() {
        return super.describe() + ", выпуск №" + issue;
    }

    public int getIssue() {
        return issue;
    }
}