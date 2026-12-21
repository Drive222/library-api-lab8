package kg.course.library.domain;

/**
 * Читательский билет.
 */
public class ReaderCard {

    private final String number;
    private final String fullName;
    private final int maxItems;
    private int itemsOnHand;

    public ReaderCard(String number, String fullName, int maxItems) {
        if (!isValidNumber(number)) {
            throw new IllegalArgumentException(
                    "Номер билета должен иметь формат R-00000: " + number);
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("ФИО не должно быть пустым");
        }
        if (maxItems < 1) {
            throw new IllegalArgumentException("Лимит книг должен быть не меньше 1: " + maxItems);
        }
        this.number = number;
        this.fullName = fullName.trim();
        this.maxItems = maxItems;
        this.itemsOnHand = 0;
    }

    private static boolean isValidNumber(String number) {
        if (number == null || number.length() != 7) {
            return false;
        }
        if (number.charAt(0) != 'R' || number.charAt(1) != '-') {
            return false;
        }
        for (int i = 2; i < number.length(); i++) {
            char c = number.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    public void take() {
        if (itemsOnHand >= maxItems) {
            throw new IllegalStateException(
                    "Превышен лимит книг на руках (" + maxItems + ") у билета " + number);
        }
        itemsOnHand++;
    }

    public void giveBack() {
        if (itemsOnHand == 0) {
            throw new IllegalStateException("На руках нет книг у билета " + number);
        }
        itemsOnHand--;
    }

    public String getNumber() {
        return number;
    }

    public String getFullName() {
        return fullName;
    }

    public int getMaxItems() {
        return maxItems;
    }

    public int getItemsOnHand() {
        return itemsOnHand;
    }

    /** Два билета равны, если совпадают их номера. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ReaderCard other = (ReaderCard) o;
        return number.equals(other.number);
    }

    /** hashCode считается по тому же полю, что и equals (по номеру). */
    @Override
    public int hashCode() {
        return number.hashCode();
    }

    @Override
    public String toString() {
        return "ReaderCard{number='" + number + "', fullName='" + fullName
                + "', maxItems=" + maxItems + ", itemsOnHand=" + itemsOnHand + "}";
    }
}