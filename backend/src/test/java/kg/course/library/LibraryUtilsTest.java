package kg.course.library;

import kg.course.library.domain.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LibraryUtilsTest {

    // ---------- average ----------

    @Test
    void averageOfSeveralValues() {
        assertEquals(2.5, LibraryUtils.average(new int[]{1, 2, 3, 4}), 1e-9);
    }

    @Test
    void averageOfSingleValue() {
        assertEquals(7.0, LibraryUtils.average(new int[]{7}), 1e-9);
    }

    @Test
    void averageWithNegativeValues() {
        assertEquals(0.0, LibraryUtils.average(new int[]{-5, 5}), 1e-9);
    }

    @Test
    void averageOfEmptyArrayThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.average(new int[0]));
    }

    @Test
    void averageOfNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.average(null));
    }

    // ---------- max ----------

    @Test
    void maxOfSeveralValues() {
        assertEquals(9, LibraryUtils.max(new int[]{5, 2, 9, -1, 7, 3}));
    }

    @Test
    void maxOfNegativeValues() {
        assertEquals(-2, LibraryUtils.max(new int[]{-10, -2, -7}));
    }

    @Test
    void maxOfSingleValue() {
        assertEquals(4, LibraryUtils.max(new int[]{4}));
    }

    @Test
    void maxOfEmptyArrayThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.max(new int[0]));
    }

    @Test
    void maxOfNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.max(null));
    }

    // ---------- sortedCopy ----------

    @Test
    void sortedCopySortsAscending() {
        int[] result = LibraryUtils.sortedCopy(new int[]{5, 2, 9, -1, 7, 3});
        assertArrayEquals(new int[]{-1, 2, 3, 5, 7, 9}, result);
    }

    @Test
    void sortedCopyKeepsDuplicates() {
        int[] result = LibraryUtils.sortedCopy(new int[]{3, 1, 3, 2, 1});
        assertArrayEquals(new int[]{1, 1, 2, 3, 3}, result);
    }

    @Test
    void sortedCopyDoesNotChangeOriginal() {
        int[] original = {5, 2, 9, -1};
        int[] result = LibraryUtils.sortedCopy(original);

        assertArrayEquals(new int[]{5, 2, 9, -1}, original);
        assertNotSame(original, result);
    }

    @Test
    void sortedCopyOfEmptyArrayIsEmpty() {
        assertArrayEquals(new int[0], LibraryUtils.sortedCopy(new int[0]));
    }

    @Test
    void sortedCopyOfNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.sortedCopy(null));
    }

    // ---------- normalizePhone ----------

    @Test
    void normalizePhoneFromLocalFormat() {
        assertEquals("+996555123456", LibraryUtils.normalizePhone("0555 123 456"));
    }

    @Test
    void normalizePhoneFromInternationalFormat() {
        assertEquals("+996555123456", LibraryUtils.normalizePhone("+996 (555) 123-456"));
    }

    @Test
    void normalizePhoneFromDigitsOnly() {
        assertEquals("+996555123456", LibraryUtils.normalizePhone("996555123456"));
    }

    @Test
    void normalizePhoneTooShortThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone("12345"));
    }

    @Test
    void normalizePhoneWithWrongCountryCodeThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone("1555123456"));
    }

    @Test
    void normalizePhoneTooLongThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone("9965551234567"));
    }

    @Test
    void normalizePhoneWithoutDigitsThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone("abc"));
    }

    @Test
    void normalizePhoneOfEmptyStringThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone(""));
    }

    @Test
    void normalizePhoneOfNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> LibraryUtils.normalizePhone(null));
    }
}