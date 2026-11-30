# Java Samples

Small Java 21 programs for interview practice. Each class covers one concept or one coding problem, and most have a `main` method you can run.

- Study notes: [InterviewQuestions.md](src/main/resources/InterviewQuestions.md), [Questions.md](src/main/resources/Questions.md) (concepts and system design), [JavaVersions.md](src/main/resources/JavaVersions.md) (Java 8 vs 11 vs 17 vs 21 vs 25), [SpringBootQuestions.md](src/main/resources/SpringBootQuestions.md) (Spring Boot, and a guide to the example app) and [Databases.md](src/main/resources/Databases.md) (SQL queries and database concepts).
- Every class starts with a short comment: what it does, **Keywords** to search for, and **First written** (the date of the first git commit that contains the code).
- The tables below are built from those comments. "Old name" is where the code lived before the clean-up on 2026-11-23. After you add a class, rebuild them with `python3 scripts/make_readme.py` (run it in the `Java8Samples` folder).

## How to run

In IntelliJ, open a class and click the green Run arrow next to `main`. From a terminal, in the `Java8Samples` folder:

```bash
mvn -q compile
java -cp target/classes arrays.TwoSum
```

To start the Spring Boot app, run `JavaSamplesApplication` in IntelliJ, or from a terminal in the `Java8Samples` folder:

```bash
mvn spring-boot:run
```

Then open http://localhost:8080/api/products. Stop the app with Ctrl+C.

- The dev profile is on by default: it adds sample data the first time, prints the SQL and turns on the H2 console at http://localhost:8080/h2-console.
- The data is saved in `~/h2/java-samples.mv.db` in your home folder, so it is still there after a restart. Delete that file to start again.
- All the endpoints, with curl examples, are in [SpringBootQuestions.md](src/main/resources/SpringBootQuestions.md#the-example-app).

## Security (login)

The app uses Spring Security. Anyone can read the data. To change it, you log in with one of two demo users:

| User | Password | Role | May do |
|---|---|---|---|
| (nobody) | | | Read: every `GET` under `/api`, plus `/hello`, Swagger and the H2 console |
| `user` | `user123` | USER | Also create and change products |
| `admin` | `admin123` | ADMIN | Everything, also create categories and delete products |

- No login, or a wrong password: **401 Unauthorized**.
- Logged in, but not allowed: **403 Forbidden**.
- With curl, add `-u user:password`. In the Swagger UI, click **Authorize** and log in.
- The rules are in [SecurityConfig](src/main/java/springboot/config/SecurityConfig.java).

For example, create a category as admin:

```bash
curl -i -u admin:admin123 -X POST http://localhost:8080/api/categories -H "Content-Type: application/json" -d '{"name":"Toys"}'
```

## Filters and interceptors

Both run code around a request, at different places:

```
request -> RequestIdFilter -> Spring Security -> DispatcherServlet -> ControllerLoggingInterceptor -> controller
```

- **[RequestIdFilter](src/main/java/springboot/web/RequestIdFilter.java)** (a filter) runs for every request, first. It gives the request an id, sends it back in the `X-Request-Id` header, adds it to every log line, and logs how long the request took.
- **[ControllerLoggingInterceptor](src/main/java/springboot/web/ControllerLoggingInterceptor.java)** (an interceptor) runs only for `/api/...` requests that get past the security filters. It names the controller method in the `X-Handled-By` header, and logs how long the controller took.
- A request that a URL rule in SecurityConfig rejects (401 or 403) gets a request id, but never reaches the interceptor. A 403 from `@PreAuthorize` (when `user` deletes a product) comes later, from the service, so the interceptor has already run.

See both headers:

```bash
curl -i http://localhost:8080/api/products
```

## Swagger (API docs)

With the app running, open http://localhost:8080/swagger-ui.html to read and try every endpoint. The spec is at http://localhost:8080/v3/api-docs. A copy is saved in [openapi.yaml](openapi.yaml), and `mvn verify` saves it again each time.

## How to run the tests

Run these in the `Java8Samples` folder. In IntelliJ you can also open a test class (like `ProductApiIT` or `CucumberIT`) and click the green Run arrow.

1. The fast tests: the classes that end in `Test` (unit tests, slice tests and a few `@SpringBootTest` tests with no web server):

```bash
mvn test
```

2. All the tests: the fast tests, the integration tests and the BDD tests:

```bash
mvn verify
```

3. Only the integration tests (the classes in `src/test/java/springboot/it`). The fast tests run first:

```bash
mvn verify -Dit.test='*IT,!CucumberIT'
```

4. Only the BDD tests (the `.feature` files in `src/test/resources/features`). The fast tests run first:

```bash
mvn verify -Dit.test=CucumberIT
```

- **Fast tests** check one class, or one layer, with mocks or an in-memory database. A few (`@SpringBootTest`) start the whole app, but no web server.
- **Integration tests** start the real app with an in-memory database and send real HTTP requests to every endpoint, for every success and error answer.
- **BDD tests** check the same things, written as plain-English examples (Given / When / Then) that anyone can read.

### Where the reports are

Every run saves its reports in `target`, Maven's build folder. Git ignores this folder, and `mvn clean` deletes it.

- `target/cucumber-reports/cucumber.html`: the BDD report. Open it in a browser.
- `target/cucumber-reports/cucumber.json`: the same BDD results as data, for CI tools (like Jenkins) that draw their own report pages.
- `target/surefire-reports`: the results of the fast tests (`mvn test`).
- `target/failsafe-reports`: the results of the integration and BDD tests (`mvn verify`).

## Packages

| Package | What's inside |
|---|---|
| [`oop`](#oop) | Object-oriented basics: inheritance, overriding, abstract classes, overloading, immutable classes, generics, pass-by-value, initialization order, Comparable vs Comparator, custom annotations (12 classes) |
| [`functional`](#functional) | Java 8 interfaces: default and static methods, functional interfaces, lambdas, method references, Optional done right (6 classes) |
| [`modern`](#modern) | Newer Java (10 to 21): var, switch expressions, text blocks, records, sealed interfaces, pattern matching, sequenced collections, and dates with java.time (from Java 8) (5 classes) |
| [`streams`](#streams) | Stream API: reduce, groupingBy, flatMap, sorting maps, employee examples (10 classes) |
| [`arrays`](#arrays) | Array problems (including the spiral matrix) (14 classes) |
| [`strings`](#strings) | String problems, and the String pool (20 classes) |
| [`datastructures`](#datastructures) | Stacks, queues, linked lists, trees, LRU caches, HashMap internals and your own HashMap, and changing a list while looping (12 classes) |
| [`numbers`](#numbers) | Number problems: reverse digits, rounding, prime, palindrome, Armstrong, factorial, Fibonacci (4 classes) |
| [`concurrency`](#concurrency) | Threads: thread basics, thread pools and rejection, CompletableFuture, virtual threads, locks and deadlock, wait and notify, latches and barriers, counting with ConcurrentHashMap (11 classes) |
| [`exceptions`](#exceptions) | try / catch / finally, try-with-resources, custom exceptions and exception chaining (3 classes) |
| [`design`](#design) | SOLID principles, design patterns (Singleton, Builder, Factory, Observer, Decorator, Template Method, Proxy) and low-level design (a rate limiter and a parking lot) (11 classes) |
| [`springboot`](#springboot) | A small Spring Boot 4.2 app: a products REST API with JPA relationships, an H2 database saved in a file, validation, error handling, Spring Security, a filter and an interceptor, paging, caching, AOP, Swagger docs and the @Transactional traps (34 classes) |
| [`model`](#model) | Shared records used by the employee examples (2 classes) |

## All classes

### oop

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [AbstractParent](src/main/java/oop/AbstractParent.java) | An abstract class can mix abstract methods (no body) with normal methods. It can't be created with `new`; `ConcreteChild` extends it. | abstract class, abstract method, concrete method | 2025-10-21 | `samples.MyAbstractClass` |
| [Circle](src/main/java/oop/Circle.java) | Child class that overrides `Shape.m1()`. | inheritance, `@Override`, runtime polymorphism | 2025-10-21 | `samples.Circle` |
| [ComparableVsComparator](src/main/java/oop/ComparableVsComparator.java) | Comparable gives a class one natural order (compareTo). A Comparator is a separate object, so the same class can be sorted in many ways. Also shows reversed(), thenComparing, nullsLast, and the TreeSet trap when compare() disagrees with equals(). | Comparable, Comparator, compareTo, natural order, Comparator.comparing, reversed, thenComparing, tie-break, nullsLast, TreeSet, consistent with equals | 2026-12-01 | - |
| [ConcreteChild](src/main/java/oop/ConcreteChild.java) | Extends an abstract class and implements an interface at the same time. | extends, implements, abstract class, interface | 2025-10-21 | `samples.ExtendAbstractClass` |
| [CustomAnnotation](src/main/java/oop/CustomAnnotation.java) | A custom annotation, NotEmptyText, and a short validate() method that finds it on fields with reflection. Spring and Bean Validation read their annotations in the same way. | custom annotation, @interface, @Retention, RetentionPolicy SOURCE vs CLASS vs RUNTIME, @Target, ElementType.FIELD, reflection, getDeclaredFields, isAnnotationPresent, setAccessible, Bean Validation | 2026-12-01 | - |
| [GenericsWildcards](src/main/java/oop/GenericsWildcards.java) | Generics with wildcards: `? extends` to read from a list and `? super` to add to a list (PECS: Producer Extends, Consumer Super), a generic method, and type erasure. | generics, wildcard, ? extends, ? super, PECS, invariance, generic method, type erasure | 2026-11-24 | - |
| [ImmutableKey](src/main/java/oop/ImmutableKey.java) | An immutable class used as a HashMap key, and what goes wrong without `equals` and `hashCode`. | immutable class, final fields, defensive copy, equals and hashCode contract, HashMap key | 2026-11-24 | - |
| [InheritanceDemo](src/main/java/oop/InheritanceDemo.java) | Runs the inheritance examples: method overriding, runtime polymorphism and an abstract class. | runtime polymorphism, dynamic dispatch, method overriding, abstract class | 2025-10-21 | `samples.MyClass` |
| [InitializationOrder](src/main/java/oop/InitializationOrder.java) | The order in which Java runs static blocks, instance blocks and constructors when you create a child object, and the trap of calling an overridden method from a constructor. | initialization order, static block, instance initializer block, constructor, super(), class loading, overridable method call in constructor | 2026-12-01 | - |
| [MethodOverloading](src/main/java/oop/MethodOverloading.java) | Which overloaded method runs for `call(null)` when there is a `call(String)` and a `call(Object)`? | overloading, null argument, most specific method, compile-time polymorphism | 2026-04-07 | `testers.A` |
| [PassByValue](src/main/java/oop/PassByValue.java) | Java is always pass-by-value: a method gets a copy of each argument. For an object, the copied value is the reference (where the object lives), so the method can change the object, but it can't make the caller's variable point to a different object. | pass by value, pass by reference, object reference, swap, method parameter, primitive vs object | 2026-12-01 | - |
| [Shape](src/main/java/oop/Shape.java) | Parent class for the inheritance example. `Circle` overrides `m1()`. | inheritance, method overriding, parent class | 2025-10-21 | `samples.Shape` |

### functional

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [Calculator](src/main/java/functional/Calculator.java) | A functional interface: exactly one abstract method, plus a default and a static method. | functional interface, default method, static interface method, Java 8 | 2023-10-23 | `samples.I1` |
| [InterfaceMethodsDemo](src/main/java/functional/InterfaceMethodsDemo.java) | Calls the three kinds of interface methods in `Calculator`: abstract, default and static. Then it implements Calculator with a lambda, which still gets the default method. | interface, abstract method, default method, static method, implements, lambda | 2023-10-23, 2026-11-25 | `samples.InterfaceTests` |
| [LambdaDemo](src/main/java/functional/LambdaDemo.java) | Sorting with an anonymous class vs a lambda, and lambdas that implement the custom functional interface `MathOperation`. | lambda expression, anonymous class, Comparator, method reference | 2025-10-21 | `samples.LambdaExample` |
| [MathOperation](src/main/java/functional/MathOperation.java) | A custom functional interface: one abstract method, so a lambda can implement it. | `@FunctionalInterface`, custom functional interface, lambda target type | 2025-10-21 | `samples.MyFunctionalInterface` |
| [MethodReferenceDemo](src/main/java/functional/MethodReferenceDemo.java) | Method reference example: `Integer::parseInt` is a short way to write `s -> Integer.parseInt(s)`. | method reference, `Function<T, R>`, static method reference | 2025-10-21 | `samples.MethodReferences` |
| [OptionalBestPractices](src/main/java/functional/OptionalBestPractices.java) | Good and bad ways to use Optional: of vs ofNullable, a map() chain instead of nested null checks, flatMap for getters that already return Optional, orElse vs orElseGet, orElseThrow, and the places where Optional should not be used. | Optional, ofNullable, map, flatMap, orElse, orElseGet, orElseThrow, null check, NullPointerException, Optional as return type, empty list instead of null | 2026-12-01 | - |

### modern

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [DateTimeDemo](src/main/java/modern/DateTimeDemo.java) | The java.time classes for one moment (LocalDate, LocalDateTime, ZonedDateTime, Instant), Duration vs Period, a shared DateTimeFormatter, a daylight-saving trap, and a fixed Clock for tests. | java.time, LocalDate, LocalDateTime, ZonedDateTime, Instant, UTC, ZoneId, Duration vs Period, DateTimeFormatter, SimpleDateFormat, thread-safe, immutable, daylight saving time (DST), plusDays vs plusHours, Clock.fixed, testing with a clock | 2026-12-01 | - |
| [NewerSyntax](src/main/java/modern/NewerSyntax.java) | Newer syntax that makes everyday code shorter: `var` (Java 10), switch expressions (Java 14) and text blocks (Java 15). | var, local variable type inference, switch expression, arrow case, yield, no fall-through, text block, String.formatted | 2026-11-24 | - |
| [RecordWithChecks](src/main/java/modern/RecordWithChecks.java) | A record that checks its values when it is created, using a compact constructor. | record, compact constructor, validation, IllegalArgumentException, defensive copy, List.copyOf, immutable | 2026-11-24 | - |
| [SequencedCollectionsDemo](src/main/java/modern/SequencedCollectionsDemo.java) | Sequenced collections (Java 21): the same methods give the first item, the last item and a reversed view of a List and a LinkedHashSet. A LinkedHashMap gets firstEntry, lastEntry and reversed. | SequencedCollection, SequencedMap, getFirst, getLast, reversed, addFirst, addLast, firstEntry, lastEntry | 2026-11-24 | - |
| [ShapeArea](src/main/java/modern/ShapeArea.java) | Java 21 style: a sealed interface, records, and pattern matching for `switch`. | sealed interface, permits, record, pattern matching for switch, record patterns, when condition | 2026-11-24 | - |

### streams

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [EmployeeGroupingAndSorting](src/main/java/streams/EmployeeGroupingAndSorting.java) | Common stream questions on an employee list: count and list the names per department, split into two groups, join the names into one string, and sort by several fields. | groupingBy, counting, mapping, partitioningBy, joining, Comparator.thenComparing | 2026-11-24 | - |
| [EmployeeStreamPractice](src/main/java/streams/EmployeeStreamPractice.java) | Stream practice on employees: a 10% raise, and upper-case names of employees earning more than 100. (The highest salary per department is in `HighestPaidByDepartment`.) | map, filter, Stream.toList | 2026-04-07 | `testers.Test9` |
| [FlattenListOfLists](src/main/java/streams/FlattenListOfLists.java) | Flatten a list of lists into one list, and also remove duplicates and sort it. | flatMap, `List<List<T>>`, distinct, sorted, Stream.toList | 2025-10-21, 2026-11-23 | `testers.Basic` and Questions.md coding question 12 |
| [GroupWordsByFirstLetter](src/main/java/streams/GroupWordsByFirstLetter.java) | Group words by their first letter. | Collectors.groupingBy, classifier function, charAt | 2026-04-07 | `testers.AugSeventeen` |
| [HighestPaidByDepartment](src/main/java/streams/HighestPaidByDepartment.java) | The highest-paid employee in each department. | groupingBy, maxBy, Comparator.comparing, Optional, record as map key | 2026-01-24 | `testers.Main` |
| [LongestAndShortestString](src/main/java/streams/LongestAndShortestString.java) | The longest and shortest string in a list, and the list sorted by length. | Stream.max, Stream.min, Comparator.comparing, String::length, sorted | 2026-01-24 | `testers.Aumni` |
| [NthHighestSalary](src/main/java/streams/NthHighestSalary.java) | Find the Nth highest salary, and the employees who earn it. Salaries can repeat. | distinct, sorted, Comparator.reverseOrder, skip, findFirst, Optional, filter | 2026-11-24 | - |
| [ReduceExamples](src/main/java/streams/ReduceExamples.java) | Sum, product and average of a list using streams. | Stream.reduce, identity value, mapToInt, average, OptionalDouble | 2025-10-21 | `testers.Sun` |
| [SalaryStatistics](src/main/java/streams/SalaryStatistics.java) | Salary statistics with streams: the average, the total with reduce, and the average by gender. | mapToInt, average, reduce, Collectors.groupingBy, Collectors.averagingInt | 2026-04-07 | `samples.LambdaExample` |
| [SortMapByKeyAndValue](src/main/java/streams/SortMapByKeyAndValue.java) | Sort a map by key, and by value from highest to lowest. | Map.Entry.comparingByKey, comparingByValue, Collectors.toMap, LinkedHashMap, TreeMap | 2025-10-21 | `testers.MahDay` |

### arrays

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [ArrayIntersection](src/main/java/arrays/ArrayIntersection.java) | The values found in both arrays, each one listed once. | HashSet, retainAll, set intersection, unique values | 2026-04-07 | `march.SampleCodes` |
| [ArrayRotation](src/main/java/arrays/ArrayRotation.java) | Rotate an array k places to the left or to the right. | array rotation, modulo index `(i + k) % n`, extra result array | 2026-04-07 | `march.SampleCodes` |
| [CountOccurrences](src/main/java/arrays/CountOccurrences.java) | Count how many times each number appears, with a loop and with streams. | HashMap.getOrDefault, Collectors.groupingBy, Collectors.counting, Comparator.reverseOrder | 2023-01-05 | `testers.Occurrences` |
| [FindDuplicates](src/main/java/arrays/FindDuplicates.java) | Find the numbers that appear more than once. | HashSet, Set.add return value, Stream.filter, duplicates | 2025-10-21 | `testers.AugSeventeen` |
| [KthNonRepeatedElement](src/main/java/arrays/KthNonRepeatedElement.java) | Find the k-th element that appears only once. | LinkedHashMap, frequency count, insertion order | 2026-04-16 | `march.SampleCodes` |
| [MaximumSubarraySum](src/main/java/arrays/MaximumSubarraySum.java) | Find the largest sum of a contiguous subarray (Kadane's algorithm). | Kadane's algorithm, dynamic programming, running sum, O(n) | 2026-11-23 | Questions.md, coding question 8 |
| [MergeSortedArrays](src/main/java/arrays/MergeSortedArrays.java) | Merge two sorted arrays in place: nums1 has empty slots at the end for the numbers of nums2. | two pointers from the end, in-place merge, O(m + n) | 2026-11-23 | Questions.md, coding question 7 |
| [MissingNumber](src/main/java/arrays/MissingNumber.java) | The array has the numbers 1 to n with one missing. Find the missing number. | count array, numbers 1 to n, sum formula n * (n + 1) / 2 | 2026-04-07 | `testers.Basic` |
| [MoveZeros](src/main/java/arrays/MoveZeros.java) | Move all zeros to the front or to the end of an array, keeping the order of the other numbers. | two pointers, write index, in-place, stable order | 2025-10-21, 2026-04-07 | `testers.AugSeventeen` |
| [SecondHighest](src/main/java/arrays/SecondHighest.java) | Find the second highest number in an array (a repeated number counts once), with streams and with one loop. | Stream.distinct, sorted, skip, one pass, Integer.MIN_VALUE | 2025-10-21, 2026-11-23 | `testers.MahDay`, `testers.Test1` and Questions.md coding question 1 |
| [SeparateZerosAndOnes](src/main/java/arrays/SeparateZerosAndOnes.java) | Rearrange an array of only 0s and 1s in place, so all 0s come first and all 1s after them. | two pointers, in-place, binary array, O(n) | 2026-11-23 | Questions.md, coding question 3 |
| [SpiralMatrix](src/main/java/arrays/SpiralMatrix.java) | Print a matrix in spiral order: right along the top, down the right side, left along the bottom, up the left side, then repeat on the inner part. | 2D array, matrix traversal, four boundaries | 2026-04-07 | `march.SpiralMatrix` |
| [TopKFrequentElements](src/main/java/arrays/TopKFrequentElements.java) | Return the k numbers that appear most often in an array. | frequency map, PriorityQueue, min-heap of size k, O(n log k) | 2026-11-23 | Questions.md, coding question 9 |
| [TwoSum](src/main/java/arrays/TwoSum.java) | Two Sum: find the positions of the two numbers that add up to a target. | HashMap, complement lookup, one pass, O(n) | 2026-01-24 | `testers.Aumni`; the same answer was also Questions.md coding question 10 |

### strings

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [AnagramCheck](src/main/java/strings/AnagramCheck.java) | Check whether two words are anagrams (made of the same letters). | anagram, char array, Arrays.sort, Arrays.equals | 2023-01-05 | `testers.Q` |
| [CharacterCount](src/main/java/strings/CharacterCount.java) | Count each character of a string, first with a loop and then with streams. | HashMap.getOrDefault, String.chars, Collectors.groupingBy, Collectors.counting | 2023-01-05 | `testers.Occurrences` |
| [CountVowels](src/main/java/strings/CountVowels.java) | Count the vowels in a string. | Set.of, method reference, String.chars, toLowerCase | 2026-04-16 | `march.T` |
| [DuplicateCharactersInWords](src/main/java/strings/DuplicateCharactersInWords.java) | Find the characters that appear more than once across a list of words. | flatMapToInt, Collectors.groupingBy, Collectors.counting, Set | 2026-11-23 | Questions.md, coding question 4 |
| [DuplicateWords](src/main/java/strings/DuplicateWords.java) | Find the words that appear more than once in a sentence, and the first character that repeats in a string. | duplicate words, first repeated character, Set.add returns false, LinkedHashSet, groupingBy, counting, ignore case | 2026-11-24 | - |
| [FirstNonRepeatedCharacter](src/main/java/strings/FirstNonRepeatedCharacter.java) | Find the first character that doesn't repeat, in three ways. | LinkedHashMap counts, Collectors.groupingBy, indexOf, lastIndexOf, O(n) vs O(n^2) | 2025-10-21, 2026-04-16, 2026-11-23 | `testers.Trying`, `march.SampleCodes` and Questions.md coding question 2 |
| [GroupAnagrams](src/main/java/strings/GroupAnagrams.java) | Group words that are made of the same letters, with a loop and with streams. | anagram, HashMap, computeIfAbsent, Collectors.groupingBy, sorted letters as key | 2026-04-07, 2026-11-23 | `march.SampleCodes` and Questions.md coding question 6 |
| [LongestCommonPrefix](src/main/java/strings/LongestCommonPrefix.java) | Find the longest prefix that all the words in an array share. | startsWith, shrinking prefix, horizontal scanning | 2026-11-23 | Questions.md, coding question 11 |
| [LongestSubstringWithoutRepeats](src/main/java/strings/LongestSubstringWithoutRepeats.java) | The length of the longest substring without repeating characters, in two ways. | sliding window, HashSet, HashMap of last positions, two pointers, O(n) | 2026-04-07, 2026-11-23 | `march.Q` and Questions.md coding question 5 |
| [Palindrome](src/main/java/strings/Palindrome.java) | Palindromes: check one word, and find all pairs of words that join into a palindrome. | palindrome, StringBuilder.reverse, two pointers, palindrome pairs | 2025-10-21, 2026-04-07 | `testers.Basic` and `march.SampleCodes` |
| [PangramCheck](src/main/java/strings/PangramCheck.java) | Check whether a sentence is a pangram (it uses every letter from a to z). | pangram, HashSet, alphabet a-z, 26 letters | 2025-10-21 | `testers.Q` |
| [ReplaceUnknownWords](src/main/java/strings/ReplaceUnknownWords.java) | Hide the words of a message that aren't in a dictionary by replacing them with "###". | HashSet lookup, split, String.join, case-insensitive match, Codility practice | 2026-04-07 | `march.Q` |
| [ReplaceWithGrowingDollars](src/main/java/strings/ReplaceWithGrowingDollars.java) | Replace each match of a character with a growing number of '$' signs: the 1st becomes "$", the 2nd "$$", the 3rd "$$$", and so on. | StringBuilder, String.repeat, counter | 2025-10-21 | `testers.Trying` |
| [ReverseString](src/main/java/strings/ReverseString.java) | Reverse a string. | StringBuilder, loop from the end, String immutability | 2026-01-24 | `testers.Basic` |
| [ReverseWords](src/main/java/strings/ReverseWords.java) | Reverse the order of the words in a sentence ("Java is fun" becomes "fun is Java"), and the follow-up: reverse the letters of each word but keep the word order. | reverse words, split on spaces, trim, StringBuilder, Collections.reverse, String.join, Collectors.joining | 2026-11-24 | - |
| [StringPool](src/main/java/strings/StringPool.java) | When two strings with the same text are the same object (so == is true), and when they are not: literals, joins done by the compiler, final variables, intern() and new String(). This is why equals() is the safe way to compare strings. | String pool, string constant pool, == vs equals, string literal, intern, compile-time constant, final variable, new String, string concatenation | 2026-12-01 | - |
| [StringRotation](src/main/java/strings/StringRotation.java) | Check if one string is a rotation of another: "erbottlewat" is "waterbottle" rotated. | string rotation, s1 + s1 trick, contains, length check | 2026-11-24 | - |
| [UncommonWords](src/main/java/strings/UncommonWords.java) | The words that appear in only one of two sentences. | LinkedHashSet, removeAll, symmetric difference, copy before changing a set | 2023-01-05 | `testers.Q` |
| [UniqueCharactersInOrder](src/main/java/strings/UniqueCharactersInOrder.java) | The unique characters of a string, in the order they first appear. | HashSet, filter(set::add), encounter order, Stream.distinct | 2025-10-21 | `testers.Occurrences` |
| [WordCount](src/main/java/strings/WordCount.java) | Count how many times each word appears in a sentence. | split, HashMap.getOrDefault, word frequency, case-sensitive | 2025-10-21 | `testers.Test1` |

### datastructures

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [BinaryTree](src/main/java/datastructures/BinaryTree.java) | Binary tree basics: visit the nodes in different orders and level by level, find the height, check a binary search tree (BST), and find the lowest common ancestor. | TreeNode, recursion, inorder, preorder, postorder, level order (BFS with a queue), height, BST check, lowest common ancestor (LCA) | 2026-11-24 | - |
| [HashMapInternals](src/main/java/datastructures/HashMapInternals.java) | How HashMap picks a bucket for a key, and the traps around it: keys that all have the same hash code, a key that changes after put(), and null keys in HashMap vs ConcurrentHashMap. | HashMap internals, bucket index, hashCode, hash spreading, power of two, hash collision, treeify, mutable key, null key, ConcurrentHashMap | 2026-12-01 | - |
| [LRUCache](src/main/java/datastructures/LRUCache.java) | Design a data structure that follows the rules of a Least Recently Used (LRU) cache, without extending any Map class. | LRU cache, HashMap, doubly linked list, dummy head and tail, O(1) | 2026-04-07 | `model.LRUCache` and `model.Test` |
| [LRUCacheWithLinkedHashMap](src/main/java/datastructures/LRUCacheWithLinkedHashMap.java) | The short way to build an LRU cache: extend LinkedHashMap, keep the entries in access order, and remove the least recently used entry when the cache is full. LRUCache builds the same thing by hand. | LRU cache, LinkedHashMap, access order, removeEldestEntry, serialVersionUID | 2026-11-24 | - |
| [LinkedListCycle](src/main/java/datastructures/LinkedListCycle.java) | Detect a loop (cycle) in a linked list, in two ways: (1) Remember the visited nodes in a set: simple, but uses O(n) extra space. (2) Floyd's cycle algorithm (tortoise and hare): uses O(1) extra space. | Floyd's cycle detection, tortoise and hare, slow and fast pointers, HashSet | 2026-04-07 | `march.FloydCycleAlgo` |
| [MinStack](src/main/java/datastructures/MinStack.java) | A stack that can also give its smallest item in O(1) time: push, pop, top and getMin. | min stack, two stacks, ArrayDeque as a stack, O(1) getMin | 2026-11-24 | - |
| [ModifyListWhileLooping](src/main/java/datastructures/ModifyListWhileLooping.java) | Removing items from a list in a for-each loop usually throws ConcurrentModificationException. Three safe ways to do it: Iterator.remove, removeIf and CopyOnWriteArrayList. | ConcurrentModificationException, fail-fast iterator, Iterator.remove, removeIf, CopyOnWriteArrayList, fail-safe, remove(Object) vs remove(int) | 2026-11-24 | - |
| [MyHashMap](src/main/java/datastructures/MyHashMap.java) | A small HashMap written by hand: an array of buckets, where each bucket is a linked list of nodes. It has put, get, remove and size, and doubles the array when it is 75% full. | implement your own HashMap, buckets, separate chaining, linked list, hash collision, load factor, resize, rehash, generic array | 2026-12-01 | - |
| [QueueUsingTwoStacks](src/main/java/datastructures/QueueUsingTwoStacks.java) | Build a queue (first in, first out) using two stacks (last in, first out). | queue, two stacks, FIFO, LIFO, amortized O(1), ArrayDeque | 2026-11-24 | - |
| [ReverseLinkedList](src/main/java/datastructures/ReverseLinkedList.java) | Reverse a linked list. | LinkedList, Collections.reverse, three pointers (prev, curr, next) | 2025-10-21 | `testers.Basic` |
| [SinglyLinkedList](src/main/java/datastructures/SinglyLinkedList.java) | Your own singly linked list (no java.util.LinkedList): reverse it with a loop and with recursion, find the middle node, and remove the Nth node from the end. | Node class, prev/curr/next pointers, recursion, slow and fast pointers, dummy node | 2026-11-24 | - |
| [ValidParentheses](src/main/java/datastructures/ValidParentheses.java) | Check that every bracket in a string is closed by the same type, in the right order. Supports (), {} and []. | stack, ArrayDeque, Deque, push and pop, bracket matching | 2026-04-07 | `march.CheckParenthesis` |

### numbers

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [ClassicNumberPrograms](src/main/java/numbers/ClassicNumberPrograms.java) | Classic number programs: check for a prime number, a palindrome number and an Armstrong number, and work out a big factorial with BigInteger. | prime number, square root limit, palindrome number, reverse digits, Armstrong number, factorial, BigInteger, long overflow | 2026-11-24 | - |
| [Fibonacci](src/main/java/numbers/Fibonacci.java) | Fibonacci numbers (0, 1, 1, 2, 3, 5, 8, ...): each one is the sum of the two before it. Shown with a loop, with recursion, with recursion that saves its answers (memoization), and with Stream.iterate. | Fibonacci, loop, recursion, memoization, HashMap, Stream.iterate, O(n) vs O(2^n) | 2026-11-24 | - |
| [ReverseInteger](src/main/java/numbers/ReverseInteger.java) | Reverse the digits of a number: 12345 becomes 54321. | modulo 10, integer division, digits, int overflow | 2026-04-07 | `testers.Basic` |
| [RoundToTwoDecimals](src/main/java/numbers/RoundToTwoDecimals.java) | Round 8.547 to two decimal places (8.55). | Math.round, decimal places, BigDecimal for money | 2026-04-07 | `testers.A` |

### concurrency

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [CallServicesInParallel](src/main/java/concurrency/CallServicesInParallel.java) | Call 3 slow services at the same time, wait for all of them with allOf, and use a fallback value when a service fails or is too slow. | CompletableFuture, supplyAsync, allOf, join, exceptionally, completeOnTimeout, orTimeout, fallback value, own thread pool | 2026-11-24 | - |
| [ConcurrentMapCounting](src/main/java/concurrency/ConcurrentMapCounting.java) | Several threads count the same words in a ConcurrentHashMap. "Get, then put" loses counts even on this thread-safe map, while merge() adds each word in one safe step. | ConcurrentHashMap, race condition, check-then-act, compound action, lost update, atomic, merge, compute, putIfAbsent, word count | 2026-12-01 | - |
| [CounterRace](src/main/java/concurrency/CounterRace.java) | Many threads add 1 to the same counter. Why `volatile` is not enough, and what to use instead. | race condition, count++ is not atomic, volatile, AtomicInteger, synchronized | 2026-11-24 | - |
| [DeadlockDemo](src/main/java/concurrency/DeadlockDemo.java) | Deadlock: two threads wait for each other forever. How it happens, how to find it, and how to fix it. | deadlock, lock order, synchronized, ThreadMXBean, thread dump, jstack, tryLock | 2026-11-24 | - |
| [LatchAndBarrier](src/main/java/concurrency/LatchAndBarrier.java) | Make threads wait for each other with a CountDownLatch (wait until N tasks are done) and a CyclicBarrier (N threads wait at a meeting point, then all go on together). | CountDownLatch, countDown, await, CyclicBarrier, barrier action, reusable, Semaphore | 2026-11-24 | - |
| [OddEvenPrinter](src/main/java/concurrency/OddEvenPrinter.java) | Two threads print the numbers 1 to 10 in order: one prints the odd numbers, the other prints the even numbers. | wait and notify, synchronized, shared lock, taking turns between threads | 2026-11-24 | - |
| [ParallelProductAndSum](src/main/java/concurrency/ParallelProductAndSum.java) | Use 2 threads: one multiplies 1 to 10 (1 x 2 x 3 x ... x 10), the other adds 20 to 30 (20 + 21 + ... + 30). Print product + sum. | CompletableFuture, supplyAsync, thenCombine, join, ForkJoinPool | 2026-04-16 | `march.T` |
| [ProducerConsumer](src/main/java/concurrency/ProducerConsumer.java) | Producer-consumer: one thread puts items into a box with limited space, another thread takes them out. Shown with a BlockingQueue (the easy way) and with wait and notify (the classic way). | BlockingQueue, ArrayBlockingQueue, put and take, wait and notifyAll, bounded buffer | 2026-11-24 | - |
| [ThreadBasics](src/main/java/concurrency/ThreadBasics.java) | Thread basics: three ways to run code on another thread, start() vs run(), join(), and the states a thread goes through. | Thread, Runnable, Callable, Future, ExecutorService, ExecutionException, start vs run, join, thread states, getState, sleep vs wait, shutdown vs shutdownNow | 2026-12-01 | - |
| [ThreadPoolDemo](src/main/java/concurrency/ThreadPoolDemo.java) | A ThreadPoolExecutor with 1 thread and room for 1 waiting task gets a 3rd task. AbortPolicy rejects it with an exception, and CallerRunsPolicy makes the caller run it. | ThreadPoolExecutor, core pool size, maximum pool size, keep-alive time, bounded queue, ArrayBlockingQueue, rejection policy, AbortPolicy, CallerRunsPolicy, RejectedExecutionException, newFixedThreadPool, unbounded queue, back-pressure | 2026-12-01 | - |
| [VirtualThreadsDemo](src/main/java/concurrency/VirtualThreadsDemo.java) | Virtual threads (Java 21): run thousands of tasks that wait, compare with a normal thread pool, and limit how many tasks call a slow service at the same time. | virtual threads, Executors.newVirtualThreadPerTaskExecutor, fixed thread pool, Semaphore, tasks that wait (I/O) | 2026-11-24 | - |

### exceptions

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [ExceptionChaining](src/main/java/exceptions/ExceptionChaining.java) | Exception chaining: the service catches a checked SQLException and throws its own unchecked exception with the SQLException inside, as the cause. Also shows the mistake that loses the cause, and a multi-catch block. | exception chaining, wrapping exceptions, cause, getCause, Caused by, root cause, custom exception, checked vs unchecked, SQLException, stack trace, multi-catch | 2026-12-01 | - |
| [FinallyReturn](src/main/java/exceptions/FinallyReturn.java) | Tricky question: the try block throws, catch returns -2 and finally returns -3. What does the method return? | try/catch/finally, return in finally, swallowed exception | 2025-10-21 | `testers.Trying` |
| [TryWithResources](src/main/java/exceptions/TryWithResources.java) | try-with-resources closes resources for you, even when an exception is thrown. Shown with our own AutoCloseable class and our own (custom) exception. | try-with-resources, AutoCloseable, close order, suppressed exception, custom exception, checked vs unchecked exception | 2026-11-24 | - |

### design

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [BreakingSingletons](src/main/java/design/BreakingSingletons.java) | Two ways to break a Singleton (reflection and serialization), the fix for each, and why an enum singleton is safe from both. | Singleton, reflection, setAccessible, serialization, deserialization, readResolve, enum singleton, holder class, Serializable | 2026-12-01 | - |
| [BuilderPattern](src/main/java/design/BuilderPattern.java) | The Builder pattern: build an object with many optional fields step by step, with readable code instead of one long constructor. | Builder pattern, telescoping constructor, method chaining, fluent API, immutable object, Lombok @Builder | 2026-11-24 | - |
| [DecoratorPattern](src/main/java/design/DecoratorPattern.java) | The Decorator pattern: wrap an object in another object with the same interface to add a feature, and stack the wrappers in any order instead of writing a subclass for every mix. | Decorator pattern, wrapper, composition over inheritance, has-a vs is-a, BufferedReader, InputStreamReader, Collections.unmodifiableList, view vs copy | 2026-12-01 | - |
| [FactoryPattern](src/main/java/design/FactoryPattern.java) | The Factory pattern: one method decides which class to create, so callers ask the factory for a Payment and never call new themselves. | Factory pattern, simple factory, factory method, abstract factory, static factory method, List.of, Executors, Calendar.getInstance, BeanFactory, Spring @Bean method | 2026-12-01 | - |
| [ObserverPattern](src/main/java/design/ObserverPattern.java) | The Observer pattern: a publisher keeps a list of listeners and calls all of them when an order is placed, so it never needs to know what each listener does. | Observer pattern, publish-subscribe, listener, event, loose coupling, memory leak, CopyOnWriteArrayList, ApplicationEventPublisher, @EventListener, Kafka | 2026-12-01 | - |
| [ParkingLot](src/main/java/design/ParkingLot.java) | A small low-level design: a parking lot that parks a vehicle in the first free spot that is big enough, gives back a ticket, and frees the spot when the vehicle leaves. | low-level design (LLD), parking lot, object-oriented design, enum, record, Optional, synchronized, first fit, Strategy for pricing | 2026-12-01 | - |
| [ProxyPattern](src/main/java/design/ProxyPattern.java) | The Proxy pattern: a stand-in object with the same interface runs extra code ("begin" and "commit") around each call to the real object. This is how Spring's @Transactional works. | Proxy pattern, java.lang.reflect.Proxy, InvocationHandler, dynamic proxy, CGLIB, Spring AOP, @Transactional, self-invocation, proxy vs decorator | 2026-12-01 | - |
| [RateLimiter](src/main/java/design/RateLimiter.java) | A token bucket rate limiter that is safe for many threads: each request takes a token, and tokens come back at a fixed rate, worked out from the time that has passed. | rate limiter, token bucket, fixed window, sliding window, burst, refill, synchronized, LongSupplier, fake clock, HTTP 429, Redis | 2026-12-01 | - |
| [Singletons](src/main/java/design/Singletons.java) | Three thread-safe ways to write a Singleton (a class that has only one object). | Singleton, double-checked locking, volatile, holder class, enum singleton | 2026-11-24 | - |
| [SolidPrinciples](src/main/java/design/SolidPrinciples.java) | The five SOLID principles. Each one has a small example that breaks the rule, the problem that causes, and the same example written the right way. | SOLID, single responsibility (SRP), open/closed (OCP), Liskov substitution (LSP), interface segregation (ISP), dependency inversion (DIP), Strategy pattern, constructor injection | 2026-11-24 | - |
| [TemplateMethodPattern](src/main/java/design/TemplateMethodPattern.java) | The Template Method pattern: a parent class fixes the steps of a job (read, parse, save), and each child class writes only the step that is different (parse). | Template Method pattern, abstract class, final method, hook method, inheritance, AbstractList, HttpServlet, JdbcTemplate, callback | 2026-12-01 | - |

### springboot

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [JavaSamplesApplication](src/main/java/springboot/JavaSamplesApplication.java) | The starting point of a small Spring Boot web app: a products REST API with an H2 database. Run it, then open http://localhost:8080/api/products in a browser. | Spring Boot, @SpringBootApplication, SpringApplication.run, auto-configuration, component scan, @ConfigurationPropertiesScan, embedded Tomcat | 2026-11-25 | - |
| [aop.LogExecutionTime](src/main/java/springboot/aop/LogExecutionTime.java) | Put this on a method of a Spring bean to log how long the method takes. LogExecutionTimeAspect does the work. | custom annotation, @Target, @Retention, AOP pointcut, marker annotation | 2026-12-01 | - |
| [aop.LogExecutionTimeAspect](src/main/java/springboot/aop/LogExecutionTimeAspect.java) | An aspect that logs how long every method marked with @LogExecutionTime takes, without changing those methods. | AOP, @Aspect, @Around, ProceedingJoinPoint, pointcut, advice, join point, cross-cutting concern, Spring proxy | 2026-12-01 | - |
| [config.AppProperties](src/main/java/springboot/config/AppProperties.java) | Our own settings from application.yml (everything under "app"), as one typed object that is checked when the app starts. | @ConfigurationProperties, @Validated, record, type-safe configuration, relaxed binding, fail fast | 2026-11-26 | - |
| [config.CacheConfig](src/main/java/springboot/config/CacheConfig.java) | Turns on Spring's cache annotations (@Cacheable, @CacheEvict), used in ProductService. | caching, @EnableCaching, @Cacheable, @CacheEvict, cache manager, in-memory cache | 2026-12-01 | - |
| [config.OpenApiConfig](src/main/java/springboot/config/OpenApiConfig.java) | The title and description of the API in the Swagger (OpenAPI) spec. springdoc builds the rest of the spec by reading the controllers. | OpenAPI, Swagger, springdoc, @OpenAPIDefinition, @Info, @SecurityScheme, API documentation | 2026-11-30 | - |
| [config.SampleDataConfig](src/main/java/springboot/config/SampleDataConfig.java) | Adds a few categories, products and tags when the app starts in the dev profile, so the API has data to show. It adds them only once, because the database is a file. | @Configuration, @Bean, @Profile, CommandLineRunner, sample data | 2026-11-26 | - |
| [config.SecurityConfig](src/main/java/springboot/config/SecurityConfig.java) | Spring Security for the API: who may call which URL, the two demo users, how passwords are stored, and the JSON answers for 401 and 403. | Spring Security, SecurityFilterChain, authorizeHttpRequests, HTTP Basic, stateless, CSRF, BCryptPasswordEncoder, UserDetailsService, @EnableMethodSecurity, 401 vs 403, AuthenticationEntryPoint, AccessDeniedHandler | 2026-12-01 | - |
| [config.WebConfig](src/main/java/springboot/config/WebConfig.java) | Spring MVC settings: here, which URLs ControllerLoggingInterceptor runs for. | WebMvcConfigurer, addInterceptors, InterceptorRegistry, path patterns | 2026-12-01 | - |
| [controller.CategoryController](src/main/java/springboot/controller/CategoryController.java) | The categories REST API: list the categories, create one, and list the products of one category (a nested URL). | @RestController, @RequestMapping, @GetMapping, @PostMapping, @PathVariable, nested resource, 201 Created, 409 Conflict, OpenAPI with @Tag and @Operation | 2026-11-26 | - |
| [controller.HelloController](src/main/java/springboot/controller/HelloController.java) | A small REST endpoint to see the app working: GET /hello returns a welcome message from the configuration. It reads one setting with @Value and the others with @ConfigurationProperties. | @RestController, @GetMapping, @Value, @ConfigurationProperties, constructor injection, profiles, produces | 2026-11-25 | - |
| [controller.ProductController](src/main/java/springboot/controller/ProductController.java) | The products REST API: create, read, update and delete (CRUD), each with the right HTTP method and status code. | @RestController, @RequestMapping, @GetMapping, @PostMapping, @PutMapping, PATCH with @PatchMapping, DELETE with @DeleteMapping, @PathVariable, @RequestParam, @RequestBody, validation with @Valid, ResponseEntity, @ResponseStatus, 201 Created, Location header, 204 No Content, OpenAPI with @Tag, @Operation and @ApiResponse | 2026-11-26 | - |
| [dto.CategoryRequest](src/main/java/springboot/dto/CategoryRequest.java) | The JSON body to create a category. | DTO, record, @NotBlank, @Size | 2026-11-26 | - |
| [dto.CategoryResponse](src/main/java/springboot/dto/CategoryResponse.java) | The JSON the API sends back for a category, with how many products it has. CategoryRepository builds it straight from a JPQL query. | DTO, record, JPQL constructor expression, projection | 2026-11-26 | - |
| [dto.PriceUpdateRequest](src/main/java/springboot/dto/PriceUpdateRequest.java) | The JSON body for PATCH /api/products/{id}/price: change only the price. | DTO, PATCH, partial update, Bean Validation | 2026-11-26 | - |
| [dto.ProductRequest](src/main/java/springboot/dto/ProductRequest.java) | The JSON body to create (POST) or replace (PUT) a product, with the rules each field must follow. The controller checks them with @Valid. | DTO, record, Bean Validation, @NotBlank, @NotNull, @Positive, @PositiveOrZero, size and digit limits with @Size and @Digits, container element constraints | 2026-11-26 | - |
| [dto.ProductResponse](src/main/java/springboot/dto/ProductResponse.java) | The JSON the API sends back for a product. Built from the entity inside the service's transaction, so the lazy fields can still be loaded. | DTO, record, static factory method, entity to DTO mapping | 2026-11-26 | - |
| [entity.Category](src/main/java/springboot/entity/Category.java) | A product category, like "Books". One category has many products: the one-to-many side of the two-way (bidirectional) relationship with Product. | @Entity, @Table, @Id, @GeneratedValue, @Column, @OneToMany, mappedBy, inverse side, bidirectional relationship, helper method | 2026-11-26 | - |
| [entity.Product](src/main/java/springboot/entity/Product.java) | A product, and the owning side of all three relationships: many-to-one with Category, one-to-one with ProductDetails, and many-to-many with Tag. | @Entity, @ManyToOne, @OneToOne, @ManyToMany, @JoinColumn, @JoinTable, owning side, foreign key, FetchType.LAZY, cascade, orphanRemoval, optimistic locking, @Version, enums with @Enumerated, @PrePersist, @PreUpdate, @Index | 2026-11-26 | - |
| [entity.ProductDetails](src/main/java/springboot/entity/ProductDetails.java) | Extra information about one product, kept in its own table. Product points to it with a one-to-one relationship. | @Entity, @OneToOne target, one-way (unidirectional) relationship, separate table for optional or large data | 2026-11-26 | - |
| [entity.ProductStatus](src/main/java/springboot/entity/ProductStatus.java) | The state of a product. Product saves it as text ("ACTIVE") with `@Enumerated(EnumType.STRING)`. | enum, @Enumerated, EnumType.STRING vs EnumType.ORDINAL | 2026-11-26 | - |
| [entity.Tag](src/main/java/springboot/entity/Tag.java) | A label like "sale" or "bestseller". A product has many tags and a tag is on many products: the inverse side of the many-to-many relationship with Product. | @ManyToMany, mappedBy, inverse side, join table, equals and hashCode for entities, business key | 2026-11-26 | - |
| [exception.DuplicateResourceException](src/main/java/springboot/exception/DuplicateResourceException.java) | Thrown when a new item would break a unique rule, like a second category called "Books". GlobalExceptionHandler turns it into a "409 Conflict" answer. | custom exception, unchecked exception, 409 Conflict, unique constraint | 2026-11-26 | - |
| [exception.GlobalExceptionHandler](src/main/java/springboot/exception/GlobalExceptionHandler.java) | One place that turns exceptions from every controller into clean error answers in the standard ProblemDetail format (RFC 9457), with the right status code. | @RestControllerAdvice, @ExceptionHandler, ProblemDetail, RFC 9457, ResponseEntityExceptionHandler, MethodArgumentNotValidException, 400, 403, 404, 409, 500 | 2026-11-26 | - |
| [exception.ResourceNotFoundException](src/main/java/springboot/exception/ResourceNotFoundException.java) | Thrown when a product or category with the given id doesn't exist. GlobalExceptionHandler turns it into a "404 Not Found" answer. | custom exception, unchecked exception, RuntimeException, 404 Not Found | 2026-11-26 | - |
| [repository.CategoryRepository](src/main/java/springboot/repository/CategoryRepository.java) | Database access for categories. Spring Data JPA writes the class behind this interface, so there is no implementation to write. | JpaRepository, derived query, existsBy, @Query, JPQL, LEFT JOIN, GROUP BY, constructor expression (DTO projection) | 2026-11-26 | - |
| [repository.ProductRepository](src/main/java/springboot/repository/ProductRepository.java) | Database access for products, with two ways to avoid the N+1 problem: @EntityGraph and JOIN FETCH. | JpaRepository, derived query, @EntityGraph, @Query, JOIN FETCH, @Param, N+1 problem, paging with Pageable and Page | 2026-11-26 | - |
| [repository.TagRepository](src/main/java/springboot/repository/TagRepository.java) | Database access for tags. | JpaRepository, derived query, findBy, Optional | 2026-11-26 | - |
| [service.CategoryService](src/main/java/springboot/service/CategoryService.java) | The business logic for categories: list them with their product counts, and create new ones with unique names. | @Service, @Transactional, readOnly, business rule, 409 Conflict | 2026-11-26 | - |
| [service.InnerTransactionService](src/main/java/springboot/service/InnerTransactionService.java) | The "inner" methods for traps 5 and 6 in TransactionTrapsService. They are in a separate bean, so the calls go through the Spring proxy and their @Transactional settings work. | @Transactional, propagation, REQUIRES_NEW, REQUIRED, nested transaction calls | 2026-12-01 | - |
| [service.ProductService](src/main/java/springboot/service/ProductService.java) | The business logic for products: read, create, update and delete them in transactions, and turn entities into DTOs. The controller calls it; it calls the repositories. | @Service, @Transactional, readOnly, constructor injection, dirty checking, flush, cascade, entity to DTO, SLF4J logging, method security with @PreAuthorize, paging, caching with @Cacheable and @CacheEvict, AOP with a custom annotation | 2026-11-26 | - |
| [service.TransactionTrapsService](src/main/java/springboot/service/TransactionTrapsService.java) | The common @Transactional traps, one small method each. Every method saves a category and then fails; TransactionTrapsTest checks whether the save was kept. Only for study: the REST API doesn't use this class. | @Transactional, rollback, checked vs unchecked exception, rollbackFor, caught exception, self-invocation, Spring proxy, REQUIRES_NEW, rollback-only, UnexpectedRollbackException | 2026-11-26 | - |
| [web.ControllerLoggingInterceptor](src/main/java/springboot/web/ControllerLoggingInterceptor.java) | A Spring MVC interceptor that knows which controller method handles the request. It names the method in the X-Handled-By header and logs how long the controller took. | HandlerInterceptor, preHandle, postHandle, afterCompletion, HandlerMethod, WebMvcConfigurer, filter vs interceptor | 2026-12-01 | - |
| [web.RequestIdFilter](src/main/java/springboot/web/RequestIdFilter.java) | A servlet filter that gives every request an id, puts it in every log line, sends it back in the X-Request-Id header, and logs how long the whole request took. | servlet filter, OncePerRequestFilter, @Order, FilterChain, MDC, request id, correlation id, logging, filter vs interceptor | 2026-12-01 | - |

### model

| Class | What it shows | Keywords | First written | Old name |
|---|---|---|---|---|
| [Department](src/main/java/model/Department.java) | A department. Records generate equals() and hashCode(), so it works as a map key when grouping employees by department. | record, equals and hashCode, map key | 2026-01-24 | - |
| [Employee](src/main/java/model/Employee.java) | An employee, used by the employee examples in the `streams` package. | record, immutable data class, accessor methods | 2026-01-24 | - |

## Test classes

The tests are in `src/test/java`. Classes that end in `Test` are fast tests (`mvn test`); classes that end in `IT` are integration and BDD tests (`mvn verify`). The BDD scenarios are the `.feature` files in `src/test/resources/features`.

| Class | What it shows | Keywords | First written |
|---|---|---|---|
| [springboot.aop.LogExecutionTimeAspectTest](src/test/java/springboot/aop/LogExecutionTimeAspectTest.java) | Checks that LogExecutionTimeAspect runs around a method marked with @LogExecutionTime, by reading the log output. | AOP, @Aspect, @Around, OutputCaptureExtension, CapturedOutput, @SpringBootTest | 2026-12-01 |
| [springboot.bdd.ApiSteps](src/test/java/springboot/bdd/ApiSteps.java) | The step definitions: the Java code behind each Given / When / Then line of the .feature files. The steps are general (send a request, check a field), so new scenarios need no new Java code. | Cucumber, step definitions, @Given, @When, @Then, @Before hook, DataTable, DocString, Cucumber expressions, JsonPath, RestTestClient, HTTP Basic login | 2026-11-30 |
| [springboot.bdd.CucumberIT](src/test/java/springboot/bdd/CucumberIT.java) | Runs all the BDD tests: every .feature file in src/test/resources/features, with the steps in ApiSteps. Run this class to run them all. | BDD, Cucumber, Gherkin, JUnit Platform Suite, @Suite, @IncludeEngines, feature files with @SelectPackages, glue, HTML and JSON reports | 2026-11-30 |
| [springboot.bdd.CucumberSpringConfiguration](src/test/java/springboot/bdd/CucumberSpringConfiguration.java) | Tells Cucumber how to start Spring for the BDD tests: the real app on a free port, with the in-memory database of the "test" profile. | Cucumber, cucumber-spring, @CucumberContextConfiguration, @SpringBootTest, RANDOM_PORT, @ActiveProfiles | 2026-11-30 |
| [springboot.controller.ProductControllerTest](src/test/java/springboot/controller/ProductControllerTest.java) | A web-layer test of ProductController: it checks the URLs, JSON, status codes and error answers, with a mock service and no server or database. | @WebMvcTest, MockMvc, @MockitoBean, jsonPath, status codes, slice test, login with @WithMockUser and @WithAnonymousUser, @Import | 2026-11-26 |
| [springboot.exception.GlobalExceptionHandlerTest](src/test/java/springboot/exception/GlobalExceptionHandlerTest.java) | Unit tests for the error answers that the API tests can't easily cause: an unexpected error (500) and a change the database refuses (409). | unit test, @RestControllerAdvice, ProblemDetail, 500 Internal Server Error, 409 Conflict, DataIntegrityViolationException | 2026-12-01 |
| [springboot.it.CategoryApiIT](src/test/java/springboot/it/CategoryApiIT.java) | Integration tests for every categories endpoint: list with counts, create, duplicates, validation, and the products of one category. | integration test, REST API test, RestTestClient, 200, 201, 400, 404, 405, 409 | 2026-11-30 |
| [springboot.it.FilterAndInterceptorIT](src/test/java/springboot/it/FilterAndInterceptorIT.java) | Integration tests that show where RequestIdFilter and ControllerLoggingInterceptor run: the filter on every request, the interceptor only for /api requests that get past the security filters. | servlet filter, HandlerInterceptor, X-Request-Id, request flow, filter vs interceptor, Spring Security filter chain | 2026-12-01 |
| [springboot.it.HelloAndApiDocsIT](src/test/java/springboot/it/HelloAndApiDocsIT.java) | Integration tests for GET /hello and the Swagger (OpenAPI) spec. It also saves the spec to openapi.yaml, so the file in the project is always up to date. | integration test, OpenAPI, Swagger UI, springdoc, /v3/api-docs, profiles | 2026-11-30 |
| [springboot.it.IntegrationTestBase](src/test/java/springboot/it/IntegrationTestBase.java) | The shared setup of the integration tests: start the real app on a free port, send real HTTP requests to it, and start every test with an empty database. | integration test, @SpringBootTest(webEnvironment = RANDOM_PORT), @LocalServerPort, RestTestClient, @ActiveProfiles, @BeforeEach, test data setup, HTTP Basic login | 2026-11-30 |
| [springboot.it.ProductApiIT](src/test/java/springboot/it/ProductApiIT.java) | Integration tests for every products endpoint: each success and each error answer, against the real running app and database. | integration test, REST API test, RestTestClient, status codes, jsonPath, ProblemDetail, 200, 201, 204, 400, 404, 405, 415 | 2026-11-30 |
| [springboot.it.SecurityIT](src/test/java/springboot/it/SecurityIT.java) | Integration tests for the security rules in SecurityConfig: what anyone, a USER and an ADMIN may do, and the 401 and 403 answers. | Spring Security, HTTP Basic, 401 Unauthorized, 403 Forbidden, roles, URL rules, method security, @PreAuthorize, WWW-Authenticate | 2026-12-01 |
| [springboot.repository.ProductRepositoryTest](src/test/java/springboot/repository/ProductRepositoryTest.java) | Checks the three relationships against a real (in-memory) database: what is saved, what cascade deletes, and the custom queries. | @DataJpaTest, TestEntityManager, flush and clear, one-to-many, many-to-one, one-to-one, many-to-many, cascade, orphanRemoval, JPQL | 2026-11-26 |
| [springboot.service.ProductCacheTest](src/test/java/springboot/service/ProductCacheTest.java) | Shows the cache on ProductService.findById: the first read is kept in the cache, the next read comes from it, and an update removes it. | caching, @Cacheable, @CacheEvict, CacheManager, @SpringBootTest | 2026-12-01 |
| [springboot.service.ProductServiceTest](src/test/java/springboot/service/ProductServiceTest.java) | A plain unit test of ProductService with Mockito: no Spring, no database, so it runs in milliseconds. The repositories are mocks (fake objects that return what we tell them to). | unit test, JUnit 6, Mockito, @ExtendWith, @Mock, @InjectMocks, when/thenReturn, verify, AssertJ, assertThatThrownBy | 2026-11-26 |
| [springboot.service.TransactionTrapsTest](src/test/java/springboot/service/TransactionTrapsTest.java) | Shows each @Transactional trap in TransactionTrapsService: it calls the method, then checks whether the saved category is still in the database. | @SpringBootTest, @AutoConfigureTestDatabase, @ActiveProfiles, rollback, checked exception, rollbackFor, self-invocation, REQUIRES_NEW, rollback-only, integration test | 2026-11-26 |
