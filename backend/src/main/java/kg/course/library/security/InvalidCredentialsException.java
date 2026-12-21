package kg.course.library.security;
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() { super("Неверное имя пользователя или пароль"); }
}
