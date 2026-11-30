package design;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Two ways to break a Singleton (reflection and serialization), the fix for each, and why an
 * enum singleton is safe from both.
 *
 * <p>Keywords: Singleton, reflection, setAccessible, serialization, deserialization,
 * readResolve, enum singleton, holder class, Serializable.
 *
 * <p>First written: 2026-12-01.
 */
public class BreakingSingletons {

    // Singletons.java shows three ways to write a singleton. This class shows how a normal
    // singleton can still end up with two objects, and how to stop that.
    // (A third way is clone(), but only if the class implements Cloneable, so just don't.)

    // No protection: a lazy singleton with a holder class (Way 2 in Singletons.java). It is
    // Serializable, so it can be turned into bytes and read back.
    static final class LazySingleton implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        private LazySingleton() {
        }

        private static final class Holder {
            private static final LazySingleton INSTANCE = new LazySingleton();
        }

        static LazySingleton getInstance() {
            return Holder.INSTANCE;
        }
    }

    // The same singleton with both fixes.
    static final class SafeSingleton implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        // Fix 1 (reflection): if the object already exists, refuse to make another one.
        private SafeSingleton() {
            if (Holder.INSTANCE != null) {
                throw new IllegalStateException("Already created, use getInstance()");
            }
        }

        private static final class Holder {
            private static final SafeSingleton INSTANCE = new SafeSingleton();
        }

        static SafeSingleton getInstance() {
            return Holder.INSTANCE;
        }

        // Fix 2 (serialization): reading an object back does NOT call its constructor, so the
        // check above can't help. Java calls readResolve() after reading, and uses what it
        // returns instead of the new object (the new object is thrown away).
        @Serial
        private Object readResolve() {
            return getInstance();
        }
    }

    // The enum singleton (Way 3 in Singletons.java). Java itself stops both attacks:
    // reflection can't create enum objects, and reading an enum back gives the same constant.
    enum EnumSingleton {
        INSTANCE
    }

    // Reflection: setAccessible(true) ignores "private", so the constructor can be called.
    static <T> T createByReflection(Class<T> type) throws ReflectiveOperationException {
        Constructor<T> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    // Serialization: write the object to a byte array and read it back (no files).
    static Object copyBySerialization(Object object) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(object);
        }
        try (ObjectInputStream in =
                     new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return in.readObject();
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("1. Reflection");
        LazySingleton lazy = LazySingleton.getInstance();
        System.out.println("No check, same object: "
                + (lazy == createByReflection(LazySingleton.class)));            // false
        try {
            createByReflection(SafeSingleton.class);
        } catch (InvocationTargetException e) {        // wraps what the constructor threw
            System.out.println("With the check: " + e.getCause().getMessage());
            // With the check: Already created, use getInstance()
        }

        System.out.println("2. Serialization");
        System.out.println("No readResolve(), same object: "
                + (lazy == copyBySerialization(lazy)));                             // false
        SafeSingleton safe = SafeSingleton.getInstance();
        System.out.println("With readResolve(), same object: "
                + (safe == copyBySerialization(safe)));                             // true

        System.out.println("3. Enum");
        EnumSingleton single = EnumSingleton.INSTANCE;
        System.out.println("After serialization, same object: "
                + (single == copyBySerialization(single)));                         // true
        try {
            // An enum's hidden constructor takes the constant's name and position: (String, int)
            Constructor<?> constructor = EnumSingleton.class.getDeclaredConstructors()[0];
            constructor.setAccessible(true);
            constructor.newInstance("SECOND", 1);
        } catch (IllegalArgumentException e) {
            System.out.println("Reflection: " + e.getMessage());
            // Reflection: Cannot reflectively create enum objects
        }
    }
}
