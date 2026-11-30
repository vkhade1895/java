package oop;

/**
 * Java is always pass-by-value: a method gets a copy of each argument. For an object, the
 * copied value is the reference (where the object lives), so the method can change the
 * object, but it can't make the caller's variable point to a different object.
 *
 * <p>Keywords: pass by value, pass by reference, object reference, swap, method parameter,
 * primitive vs object.
 *
 * <p>First written: 2026-12-01.
 */
public class PassByValue {

    // A class with a field that can change (a record's fields can't).
    static class Person {
        String name;

        Person(String name) {
            this.name = name;
        }
    }

    // 1. A primitive: the method gets its own copy of the number.
    static void addTen(int number) {
        number = number + 10;                // changes only the copy
    }

    // 2. swap() gets copies of the two references and swaps the copies. The caller's
    // variables still point to the same objects. (In C++, swap(Person& a, Person& b) works,
    // because C++ can pass by reference. Java can't, so a swap method is impossible.)
    static void swap(Person a, Person b) {
        Person temp = a;
        a = b;
        b = temp;
    }

    // 3. The copied reference points to the SAME object as the caller's variable, so a
    // change to the object's field is seen by the caller.
    static void rename(Person person) {
        person.name = "Mira";
    }

    // 4. Giving the parameter a new object changes only the copy. The caller's variable
    // still points to the old object, and the new object is thrown away.
    static void replace(Person person) {
        person = new Person("Zoe");
        person.name = "Zoe Smith";           // changes the new object only
    }

    public static void main(String[] args) {
        int number = 5;
        addTen(number);
        System.out.println("number after addTen(number): " + number);              // 5

        Person asha = new Person("Asha");
        Person ravi = new Person("Ravi");
        swap(asha, ravi);
        System.out.println("After swap(asha, ravi): asha.name = " + asha.name
                + ", ravi.name = " + ravi.name);                                    // Asha, Ravi

        Person person = new Person("Asha");
        rename(person);
        System.out.println("After rename(person): " + person.name);                // Mira

        replace(person);
        System.out.println("After replace(person): " + person.name);               // Mira

        // A String works like case 4: s = s + "!" inside a method makes a NEW String, and
        // only the method's copy points to it. The caller's s doesn't change.
    }
}
