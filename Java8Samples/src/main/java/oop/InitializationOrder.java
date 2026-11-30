package oop;

/**
 * The order in which Java runs static blocks, instance blocks and constructors when you
 * create a child object, and the trap of calling an overridden method from a constructor.
 *
 * <p>Keywords: initialization order, static block, instance initializer block, constructor,
 * super(), class loading, overridable method call in constructor.
 *
 * <p>First written: 2026-12-01.
 */
public class InitializationOrder {

    // The rules:
    //   - A static block runs once, when the class is first used. The parent's runs first.
    //   - For each new object, the parent part is built first: super() is always the first
    //     step of a constructor, even if you don't write it.
    //   - Right after super(), field values (like "= 7") and instance blocks run, in the
    //     order they are written. Then the rest of the constructor runs.

    static class Parent {
        static {
            System.out.println("1. Parent static block");
        }

        {
            System.out.println("3. Parent instance block");
        }

        Parent() {
            System.out.println("4. Parent constructor");
            // The trap: Child overrides describe(), so Child's version runs here. But the
            // Child fields are not set yet, so it sees their default values: null and 0.
            describe();
        }

        void describe() {
            System.out.println("   Parent.describe()");
        }
    }

    static class Child extends Parent {
        private String name = "Asha";
        private int age = 7;

        static {
            System.out.println("2. Child static block");
        }

        {
            System.out.println("5. Child instance block");
        }

        Child() {
            super();                         // always first, even when you don't write it
            System.out.println("6. Child constructor");
        }

        @Override
        void describe() {
            System.out.println("   Child.describe(): name = " + name + ", age = " + age);
        }
    }

    public static void main(String[] args) {
        System.out.println("First new Child():");
        new Child();
        // 1. Parent static block
        // 2. Child static block
        // 3. Parent instance block
        // 4. Parent constructor
        //    Child.describe(): name = null, age = 0     <- the trap
        // 5. Child instance block
        // 6. Child constructor

        System.out.println("\nSecond new Child(): the static blocks don't run again");
        Child child = new Child();
        // 3, 4, describe() with null and 0 again, 5, 6

        System.out.println("\nAfter the constructor has finished:");
        child.describe();                    // name = Asha, age = 7

        // Fix for the trap: from a constructor, call only methods that can't be overridden
        // (private, static or final ones).
    }
}
