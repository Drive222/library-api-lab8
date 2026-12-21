package kg.course.library.domain;

public record Isbn(String value) {

    public Isbn {
        if (value == null) {
            throw new IllegalArgumentException("ISBN не должен быть null");
        }

        // Удаляем пробелы и дефисы, строчную x заменяем на X
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == ' ' || c == '-') {
                continue;
            }
            if (c == 'x') {
                c = 'X';
            }
            sb.append(c);
        }
        value = sb.toString();

        if (!isValid(value)) {
            throw new IllegalArgumentException("Некорректный ISBN: " + value);
        }
    }

    private static boolean isValid(String s) {
        if (s.length() == 10) {
            // 9 цифр и последний символ: цифра или X
            for (int i = 0; i < 9; i++) {
                if (!isDigit(s.charAt(i))) {
                    return false;
                }
            }
            char last = s.charAt(9);
            return isDigit(last) || last == 'X';
        }
        if (s.length() == 13) {
            // 13 цифр
            for (int i = 0; i < 13; i++) {
                if (!isDigit(s.charAt(i))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}