package kg.course.library;

import kg.course.library.domain.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReaderCardTest {

    private static ReaderCard newCard(int maxItems) {
        return new ReaderCard("R-00123", "Иванов Иван Иванович", maxItems);
    }

    // ---------- создание ----------

    @Test
    void newCardHasNoItemsOnHand() {
        ReaderCard card = newCard(3);

        assertEquals("R-00123", card.getNumber());
        assertEquals("Иванов Иван Иванович", card.getFullName());
        assertEquals(3, card.getMaxItems());
        assertEquals(0, card.getItemsOnHand());
    }

    @Test
    void invalidNumberThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-1234", "Иванов Иван", 3));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("X-12345", "Иванов Иван", 3));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-12a45", "Иванов Иван", 3));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard(null, "Иванов Иван", 3));
    }

    @Test
    void blankFullNameThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-00123", "   ", 3));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-00123", null, 3));
    }

    @Test
    void limitLessThanOneThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-00123", "Иванов Иван", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ReaderCard("R-00123", "Иванов Иван", -1));
    }

    // ---------- выдача книг до лимита ----------

    @Test
    void takeIncreasesItemsOnHand() {
        ReaderCard card = newCard(3);

        card.take();
        assertEquals(1, card.getItemsOnHand());

        card.take();
        assertEquals(2, card.getItemsOnHand());
    }

    @Test
    void canTakeUpToLimit() {
        ReaderCard card = newCard(3);

        card.take();
        card.take();
        card.take();

        assertEquals(3, card.getItemsOnHand());
    }

    // ---------- превышение лимита ----------

    @Test
    void takeOverLimitThrows() {
        ReaderCard card = newCard(2);
        card.take();
        card.take();

        assertThrows(IllegalStateException.class, card::take);
    }

    @Test
    void failedTakeDoesNotChangeItemsOnHand() {
        ReaderCard card = newCard(1);
        card.take();

        assertThrows(IllegalStateException.class, card::take);

        assertEquals(1, card.getItemsOnHand());
    }

    // ---------- возврат ----------

    @Test
    void giveBackDecreasesItemsOnHand() {
        ReaderCard card = newCard(3);
        card.take();
        card.take();

        card.giveBack();

        assertEquals(1, card.getItemsOnHand());
    }

    @Test
    void giveBackWithZeroItemsThrows() {
        ReaderCard card = newCard(3);

        assertThrows(IllegalStateException.class, card::giveBack);
    }

    @Test
    void giveBackAfterReturningEverythingThrows() {
        ReaderCard card = newCard(2);
        card.take();
        card.giveBack();

        assertThrows(IllegalStateException.class, card::giveBack);
        assertEquals(0, card.getItemsOnHand());
    }

    @Test
    void canTakeAgainAfterGiveBack() {
        ReaderCard card = newCard(1);
        card.take();
        card.giveBack();

        card.take();

        assertEquals(1, card.getItemsOnHand());
    }
}