# Roadmap (TODO list)

What to add next, so this project answers the Java, Spring Boot and technical interview questions asked most. Same style as now: one concept or one problem per class with a `main` you can run, and short answers in the notes files.

Last updated: 30 Nov 2026.

## Status

| # | Section | Status |
|---|---|---|
| 1 | Core Java | To do |
| 2 | Design patterns and low-level design | To do |
| 3 | Coding problems | To do |
| 4 | Spring Boot | **Done** |
| 5 | Databases and SQL | **Done** |
| 6 | Backend and system design | To do |
| 7 | Small fixes | **Done** |

## Next steps, in this order

1. **Core Java** (section 1): the topics asked in almost every Java interview.
2. **Design patterns** (section 2).
3. **Coding problems** (section 3).
4. **Backend and system design** (section 6).

Rules for every step:

- New answers link to existing ones instead of repeating them.
- New numbers carry on from the last ones: Q98, C79, A29 and S7.

---

## 1. Core Java

Answers go in [InterviewQuestions.md](InterviewQuestions.md) Part 1.

1. HashMap internals: hashing, buckets, resizing, Java 8 trees, and what goes wrong with a bad or changing key. Code: `datastructures/HashMapInternals`.
2. Write your own simple HashMap. Code: `datastructures/MyHashMap`.
3. Pass-by-value: why `swap(a, b)` doesn't work. Code: `oop/PassByValue`.
4. Initialization order: static blocks, instance blocks and constructors. Code: `oop/InitializationOrder`.
5. The String pool, `==` and `intern()`. Code: `strings/StringPool`.
6. What a thread pool does when its queue is full (rejection policies). Code: `concurrency/ThreadPoolDemo`.
7. ConcurrentHashMap: `merge` vs "check, then put". Code: `concurrency/ConcurrentMapCounting`.
8. Exception chaining: wrap an error and keep its cause. Code: `exceptions/ExceptionChaining`.
9. A custom annotation, read with reflection. Code: `oop/CustomAnnotation`.
10. Dates and times with `java.time`. Code: `modern/DateTimeDemo`.
11. Short answers, no code: `static`, `final`, final vs finally vs finalize, nested and inner classes, access modifiers, the Object methods, shallow vs deep copy, enums, serialization, and how an ArrayList grows.
12. Short answers, no code: how garbage collection works, strong vs soft vs weak references, JDK vs JRE vs JVM, and the JIT compiler.

## 2. Design patterns and low-level design

Code goes in the `design` package. Add a "Design patterns" section to InterviewQuestions.md Part 1.

1. Factory. Code: `design/FactoryPattern`.
2. Observer. Code: `design/ObserverPattern`.
3. Decorator. Code: `design/DecoratorPattern`.
4. Template Method. Code: `design/TemplateMethodPattern`.
5. Proxy, which is how Spring's `@Transactional` works. Code: `design/ProxyPattern`.
6. How reflection and serialization can break a Singleton. Code: `design/BreakingSingletons`.
7. One table of patterns: the problem each one solves, a JDK example and a Spring example.
8. Low-level design questions: a rate limiter and a parking lot. Code: `design/RateLimiter` and `design/ParkingLot`.

## 3. Coding problems

One class per problem, plus a C entry in InterviewQuestions.md Part 2 under a heading for its pattern.

1. Binary search: `arrays/BinarySearch` and `arrays/SearchInRotatedSortedArray`.
2. Sorting: `arrays/SortingAlgorithms` (merge sort and quick sort).
3. Two pointers: `arrays/ThreeSum`, `arrays/ContainerWithMostWater`, and sorting 0s, 1s and 2s in `SeparateZerosAndOnes`.
4. Prefix sums: `arrays/BestTimeToBuyAndSellStock`, `arrays/SubarraySumEqualsK` and `arrays/ProductOfArrayExceptSelf`.
5. Intervals and heaps: `arrays/MergeIntervals` and `arrays/KthLargestElement`.
6. Dynamic programming: `numbers/ClimbingStairs`, `arrays/CoinChange` and `strings/LongestCommonSubsequence`.
7. Linked lists, trees and stacks: merge two sorted lists, find where a loop starts, a tree's diameter, invert a tree, `datastructures/NextGreaterElement` and `arrays/RotateMatrix`.
8. Graphs, in a new `graphs` package: `graphs/NumberOfIslands` and `graphs/CourseSchedule`.
9. Backtracking: `arrays/Subsets` and `strings/StringPermutations`.
10. Add the time and space (Big-O) to every solution. 45 of the 57 problem classes don't have it yet.

## 6. Backend and system design

Long answers go in [Questions.md](Questions.md), with the short version in InterviewQuestions.md Part 4.

1. Microservices basics: API gateway, service discovery, a database per service, and sync vs async calls.
2. Kafka basics: topics, partitions, consumer groups, message order and delivery guarantees.
3. Production issues: a slow API, high CPU, OutOfMemoryError, and Docker and Kubernetes basics.
4. System design basics: how to structure the answer, load balancers, caching, CAP and queues.
5. Four more designs: ticket booking, checkout with limited stock, a chat app and a news feed.

---

## Done

### 4. Spring Boot (done 26 Nov 2026)

- A small products REST API in the `springboot` package: controller, service, repository, entity, dto, exception and config.
- All four common database relationships: one-to-many, many-to-one, one-to-one and many-to-many.
- An H2 database saved in a file, so the data stays after a restart.
- Validation, one global error handler, the `@Transactional` traps, and 17 tests.
- Answers and a guide to the app: [SpringBootQuestions.md](SpringBootQuestions.md).

### 5. Databases and SQL (done 26 Nov 2026)

- 14 classic SQL queries with their results, SQL short answers, and database concepts: [Databases.md](Databases.md).

### 7. Small fixes (done 30 Nov 2026)

- The README builder is saved in `Java8Samples/scripts/make_readme.py`. After you add a class, run `python3 scripts/make_readme.py` in the `Java8Samples` folder to rebuild the README tables.
- InterviewQuestions.md and Questions.md now link to [SpringBootQuestions.md](SpringBootQuestions.md) and [Databases.md](Databases.md).
- A short README in the top folder of the repo, so GitHub shows it on the front page.

### Integration tests, BDD tests and Swagger (done 1 Dec 2026)

- 40 integration tests (`src/test/java/springboot/it`) and 52 BDD scenarios (`src/test/resources/features`) for every endpoint and every error answer.
- A Swagger UI at http://localhost:8080/swagger-ui.html, and the spec saved in `Java8Samples/openapi.yaml`.
- How to run them: see "How to run the tests" in the [README](../../../README.md#how-to-run-the-tests).
