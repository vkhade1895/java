package oop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * A custom annotation, NotEmptyText, and a short validate() method that finds it on fields
 * with reflection. Spring and Bean Validation read their annotations in the same way.
 *
 * <p>Keywords: custom annotation, @interface, @Retention, RetentionPolicy SOURCE vs CLASS vs
 * RUNTIME, @Target, ElementType.FIELD, reflection, getDeclaredFields, isAnnotationPresent,
 * setAccessible, Bean Validation.
 *
 * <p>First written: 2026-12-01.
 */
public class CustomAnnotation {

    // An annotation is a label on your code. On its own it does nothing: other code reads it
    // and acts on it. Here that is validate(). In a real app it is Spring (which reads
    // @Autowired or @Transactional) or Bean Validation (which reads @NotBlank).
    //
    // @Retention says how long the label is kept:
    // - SOURCE: only in the source code. The compiler uses it and then drops it, like the
    //   @Override annotation and @SuppressWarnings.
    // - CLASS (the default): kept in the .class file, but not loaded when the program runs,
    //   so reflection can't see it. Only tools that read .class files use it.
    // - RUNTIME: kept, and readable with reflection while the program runs. Spring and Bean
    //   Validation need this. Without it, validate() below would quietly find nothing.
    // @Target says where the label may go. FIELD means only on fields: putting it on a
    // method is a compile error.
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface NotEmptyText {
        String message() default "must not be empty";     // a setting, with a default value
    }

    static class SignUpForm {
        @NotEmptyText
        private final String name;

        @NotEmptyText(message = "please enter an email")
        private final String email;

        private final String nickname;                     // no label, so it is never checked

        SignUpForm(String name, String email, String nickname) {
            this.name = name;
            this.email = email;
            this.nickname = nickname;
        }
    }

    // Works for any object: returns one error for each labelled field that is null or blank.
    // - getDeclaredFields(): every field of the class, private ones too.
    // - isAnnotationPresent(): does this field have the label? (Only RUNTIME labels count.)
    // - setAccessible(true): turns off the "private" check, so field.get() can read the
    //   value. Frameworks do this to your classes. (Java 11+ lets a class read the private
    //   fields of its own nested classes anyway, but a class in another file needs it.)
    static List<String> validate(Object object) throws IllegalAccessException {
        List<String> errors = new ArrayList<>();
        for (Field field : object.getClass().getDeclaredFields()) {
            if (field.isAnnotationPresent(NotEmptyText.class)) {
                field.setAccessible(true);
                Object value = field.get(object);
                if (value == null || value.toString().isBlank()) {
                    String message = field.getAnnotation(NotEmptyText.class).message();
                    errors.add(field.getName() + ": " + message);
                }
            }
        }
        return errors;
    }

    public static void main(String[] args) throws IllegalAccessException {
        // The nickname is empty, but it has no label, so it is not checked
        SignUpForm good = new SignUpForm("Asha", "asha@example.com", "");
        System.out.println("good form: " + validate(good));             // []

        SignUpForm bad = new SignUpForm(" ", null, "ash");
        // [name: must not be empty, email: please enter an email]
        System.out.println("bad form: " + validate(bad));
    }
}
