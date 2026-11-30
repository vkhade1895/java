package oop;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Comparable gives a class one natural order (compareTo). A Comparator is a separate object,
 * so the same class can be sorted in many ways. Also shows reversed(), thenComparing,
 * nullsLast, and the TreeSet trap when compare() disagrees with equals().
 *
 * <p>Keywords: Comparable, Comparator, compareTo, natural order, Comparator.comparing,
 * reversed, thenComparing, tie-break, nullsLast, TreeSet, consistent with equals.
 *
 * <p>First written: 2026-12-01.
 */
public class ComparableVsComparator {

    // Comparable: the class itself decides its natural order. Here: by id.
    record Employee(int id, String name, int salary) implements Comparable<Employee> {
        @Override
        public int compareTo(Employee other) {
            return Integer.compare(id, other.id);    // not id - other.id, which can overflow
        }
    }

    static List<String> names(List<Employee> employees, Comparator<Employee> order) {
        return employees.stream().sorted(order).map(Employee::name).toList();
    }

    public static void main(String[] args) {
        List<Employee> employees = List.of(
                new Employee(3, "Ravi", 50_000),
                new Employee(1, "Asha", 70_000),
                new Employee(2, "Mira", 50_000));

        // 1. Natural order: sorted() with no argument uses compareTo().
        System.out.println("By id (Comparable): "
                + employees.stream().sorted().map(Employee::name).toList());   // [Asha, Mira, Ravi]

        // 2. Comparators give other orders, without changing the Employee class.
        Comparator<Employee> bySalary = Comparator.comparingInt(Employee::salary);
        System.out.println("By salary: " + names(employees, bySalary));        // [Ravi, Mira, Asha]
        System.out.println("By salary, highest first: "
                + names(employees, bySalary.reversed()));                      // [Asha, Ravi, Mira]

        // 3. Ravi and Mira earn the same. Without a tie-break they keep their old order (the
        // sort is "stable"), which may not be what you want. thenComparing decides ties.
        System.out.println("By salary, then name: "
                + names(employees, bySalary.thenComparing(Employee::name)));   // [Mira, Ravi, Asha]

        // 4. comparing(Employee::name) throws NullPointerException when a name is null.
        // nullsLast(...) puts the nulls at the end instead (nullsFirst puts them first).
        List<Employee> withNoName = new ArrayList<>(employees);
        withNoName.add(new Employee(4, null, 60_000));
        Comparator<Employee> byName = Comparator.comparing(Employee::name,
                Comparator.nullsLast(Comparator.naturalOrder()));
        System.out.println("By name, nulls last: "
                + names(withNoName, byName));                            // [Asha, Mira, Ravi, null]

        // 5. The TreeSet trap: a TreeSet finds duplicates with compare(), not equals().
        // Sorted only by salary, Mira (50,000) looks like a copy of Ravi (50,000), so add()
        // silently drops her. TreeMap keys have the same trap.
        Set<Employee> bySalaryOnly = new TreeSet<>(bySalary);
        bySalaryOnly.addAll(employees);
        System.out.println("TreeSet by salary only: "
                + bySalaryOnly.stream().map(Employee::name).toList());          // [Ravi, Asha]

        // Fix: add a tie-break, so compare() returns 0 only when equals() is true. This is
        // called "consistent with equals". A famous JDK example that isn't: BigDecimal "1.0"
        // and "1.00" are not equals(), but compareTo() gives 0. A HashSet keeps both, a
        // TreeSet keeps one.
        Set<Employee> withTieBreak = new TreeSet<>(bySalary.thenComparingInt(Employee::id));
        withTieBreak.addAll(employees);
        System.out.println("TreeSet with a tie-break: "
                + withTieBreak.stream().map(Employee::name).toList());         // [Mira, Ravi, Asha]
    }
}
