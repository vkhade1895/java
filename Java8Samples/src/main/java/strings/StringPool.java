package strings;

/**
 * When two strings with the same text are the same object (so == is true), and when they
 * are not: literals, joins done by the compiler, final variables, intern() and new String().
 * This is why equals() is the safe way to compare strings.
 *
 * <p>Keywords: String pool, string constant pool, == vs equals, string literal, intern,
 * compile-time constant, final variable, new String, string concatenation.
 *
 * <p>First written: 2026-12-01.
 */
public class StringPool {

    public static void main(String[] args) {
        String ab = "ab";

        // 1. Every "ab" literal in the program is the same object, kept in the String pool.
        String sameLiteral = "ab";
        System.out.println("\"ab\" == \"ab\": " + (sameLiteral == ab));                 // true

        // 2. "a" + "b" has only literals, so the compiler joins them before the program
        // runs. The .class file just says "ab", so it is the same pooled object.
        String joinedLiterals = "a" + "b";
        System.out.println("\"a\" + \"b\" == \"ab\": " + (joinedLiterals == ab));       // true

        // 3. a is a normal variable, so a + "b" is joined while the program runs. That
        // makes a NEW String object on the heap, outside the pool.
        String a = "a";
        String joinedAtRunTime = a + "b";
        System.out.println("a + \"b\" == \"ab\": " + (joinedAtRunTime == ab));          // false
        System.out.println("a + \"b\" equals \"ab\": " + joinedAtRunTime.equals(ab));   // true

        // 4. A final variable set to a literal is a constant, so the compiler joins it like
        // in case 2. (A final variable set from a method call is NOT a constant.)
        final String finalA = "a";
        String joinedConstant = finalA + "b";
        System.out.println("finalA + \"b\" == \"ab\": " + (joinedConstant == ab));      // true

        // 5. intern() returns the pool's copy of the text (and adds it if it isn't there).
        String interned = joinedAtRunTime.intern();
        System.out.println("(a + \"b\").intern() == \"ab\": " + (interned == ab));      // true

        // 6. new String("ab") always makes a new object on the heap. It can create two
        // objects: the "ab" literal in the pool (if it isn't there yet) and the new copy.
        String created = new String("ab");
        System.out.println("new String(\"ab\") == \"ab\": " + (created == ab));         // false
        System.out.println("new String(\"ab\") equals \"ab\": " + created.equals(ab));  // true

        // So == gives different answers for the same text, depending on how the string was
        // made. equals() compares the characters, so it is always right. Use equals().
    }
}
