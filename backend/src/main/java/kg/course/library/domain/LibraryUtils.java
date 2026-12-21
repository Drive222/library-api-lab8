package kg.course.library.domain;

public final class LibraryUtils {
    private LibraryUtils() {
    }
    public static double average(int[] values) {
        requireNotEmpty(values);
        long sum = 0;
        for (int value : values) {
            sum += value;
        }
        return (double) sum / values.length;
    }

    public static int max(int[] values) {
        requireNotEmpty(values);
        int max = values[0];
        for (int i = 1; i < values.length; i++) {
            if (values[i] > max) {
                max = values[i];
            }
        }
        return max;
    }
    public static int[] sortedCopy(int[] values) {
        if (values == null) {
            throw new IllegalArgumentException("Массив не должен быть null");
        }
        int[] result = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = values[i];
        }
        for (int i = 1; i < result.length; i++) {
            int key = result[i];
            int j = i - 1;
            while (j >= 0 && result[j] > key) {
                result[j + 1] = result[j];
                j--;
            }
            result[j + 1] = key;
        }
        return result;
    }

    public static String normalizePhone(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Номер телефона не должен быть null");
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        String number = digits.toString();
        if (number.length() == 10 && number.charAt(0) == '0') {
            number = "996" + number.substring(1);
        }
        if (number.length() != 12 || !number.startsWith("996")) {
            throw new IllegalArgumentException("Некорректный номер телефона: " + raw);
        }
        return "+" + number;
    }

    private static void requireNotEmpty(int[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("Массив не должен быть null или пустым");
        }
    }
}