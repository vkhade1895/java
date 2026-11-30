package functional;

import java.util.List;
import java.util.Optional;

/**
 * Good and bad ways to use Optional: of vs ofNullable, a map() chain instead of nested null
 * checks, flatMap for getters that already return Optional, orElse vs orElseGet,
 * orElseThrow, and the places where Optional should not be used.
 *
 * <p>Keywords: Optional, ofNullable, map, flatMap, orElse, orElseGet, orElseThrow, null
 * check, NullPointerException, Optional as return type, empty list instead of null.
 *
 * <p>First written: 2026-12-01.
 */
public class OptionalBestPractices {

    record Address(String city) {
    }

    // The field stays a plain value that may be null. Optional is only used as the return
    // type of a getter, so callers can't forget that the address may be missing.
    record Person(String name, Address address) {
        Optional<Address> findAddress() {
            return Optional.ofNullable(address);
        }
    }

    // One map() chain instead of nested null checks like:
    //   if (person != null && person.address() != null && person.address().city() != null)
    // map() skips the rest of the chain as soon as a step gives null.
    static String cityOf(Person person) {
        return Optional.ofNullable(person)
                .map(Person::address)
                .map(Address::city)
                .orElse("Unknown");
    }

    static String defaultName() {
        System.out.println("   defaultName() ran");
        return "Guest";
    }

    // For "no results", return an empty list: not null, and not Optional<List<String>>.
    // The caller can loop over it or call size() with no null check.
    static List<String> ordersOf(String customer) {
        return customer.equals("Asha") ? List.of("book", "pen") : List.of();
    }

    public static void main(String[] args) {
        // 1. of() is only for values that are never null. ofNullable() turns null into empty.
        try {
            Optional.of(null);
        } catch (NullPointerException e) {
            System.out.println("Optional.of(null): NullPointerException");     // thrown
        }
        System.out.println("Optional.ofNullable(null): "
                + Optional.ofNullable(null));                                   // Optional.empty

        // 2. The map() chain in cityOf()
        Person asha = new Person("Asha", new Address("Pune"));
        Person ravi = new Person("Ravi", null);
        System.out.println("cityOf(asha): " + cityOf(asha));                    // Pune
        System.out.println("cityOf(ravi): " + cityOf(ravi));                    // Unknown
        System.out.println("cityOf(null): " + cityOf(null));                    // Unknown

        // 3. findAddress() already returns an Optional, so map() puts it in a second box.
        // flatMap() keeps just one box.
        System.out.println("map: " + Optional.of(asha).map(Person::findAddress));
        // Optional[Optional[Address[city=Pune]]]
        System.out.println("flatMap: " + Optional.of(asha).flatMap(Person::findAddress));
        // Optional[Address[city=Pune]]

        // 4. orElse(defaultName()) always runs defaultName(), even when there is a value,
        // because Java works out an argument before the call. orElseGet runs it only when
        // the Optional is empty. Use orElseGet when the default is slow, like a database call.
        Optional<String> name = Optional.of("Asha");
        System.out.println("orElse: " + name.orElse(defaultName()));
        // "   defaultName() ran" is printed first, then "orElse: Asha"
        System.out.println("orElseGet: " + name.orElseGet(OptionalBestPractices::defaultName));
        // orElseGet: Asha (defaultName() did not run)

        // 5. orElseThrow: when a missing value is an error, throw your own exception with a
        // clear message. (orElseThrow() with no argument throws NoSuchElementException.)
        Optional<Person> notFound = Optional.empty();       // like findById(42) finding nothing
        try {
            notFound.orElseThrow(() -> new IllegalArgumentException("No person with id 42"));
        } catch (IllegalArgumentException e) {
            System.out.println("orElseThrow: " + e.getMessage());       // No person with id 42
        }

        // 6. Where NOT to use Optional:
        //   - Fields: it adds an extra object and isn't Serializable. Keep the field
        //     nullable and return Optional from a getter, like findAddress().
        //   - Method parameters: every caller must wrap its value, and the Optional itself
        //     can still be null. Write two methods (overloading) instead.
        //   - Collections: an empty list already means "nothing". See ordersOf().
        System.out.println("ordersOf(Ravi): " + ordersOf("Ravi"));                    // []
        System.out.println("ordersOf(Ravi).size(): " + ordersOf("Ravi").size());      // 0
    }
}
