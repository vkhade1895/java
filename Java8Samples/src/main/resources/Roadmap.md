# Roadmap

What to add next, so this project answers the Java, Spring Boot and technical interview questions asked most. Same style as now: one concept or one problem per class with a `main` you can run, and short answers in the notes files.

- New answers link to existing ones instead of repeating them.
- New numbers carry on from the last ones: Q98, C79, A29 and S7.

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
10. Add the time and space (Big-O) to every solution. Most solutions don't have it yet.

## 4. Spring Boot

Code goes in the `springboot` package. Answers go in a new `SpringBootQuestions.md`.

1. Configuration: `application.yml`, a dev profile and `@ConfigurationProperties`.
2. A `Product` entity with Spring Data JPA and an in-memory H2 database (add `spring-boot-starter-data-jpa` and `h2`).
3. A CRUD REST controller with the right status codes: 200, 201, 204, 400 and 404.
4. Input validation and one global error handler with `@RestControllerAdvice` (add `spring-boot-starter-validation`).
5. Tests with `@WebMvcTest`, `@DataJpaTest` and Mockito (add `spring-boot-starter-webmvc-test` and `spring-boot-starter-data-jpa-test`).
6. The `@Transactional` traps: a call from the same class, a checked exception, and an exception caught inside the method.
7. Answers: IoC and DI, bean lifecycle and scopes, `@Component` vs `@Bean`, `@Qualifier` vs `@Primary`, and circular dependencies.
8. Answers: how a request flows through Spring MVC, filters vs interceptors, PUT vs PATCH, and REST status codes.
9. Answers: JPA vs Hibernate, lazy vs eager loading, the N+1 problem, and dirty checking.
10. Answers: authentication vs authorization, 401 vs 403, and JWT and OAuth2 basics.
11. Answers: Actuator, and calling other services (RestClient, timeouts and retry).
12. Answers: what changed in Spring Boot 4: `spring-boot-starter-webmvc`, `@MockitoBean` instead of `@MockBean`, `RestClient` instead of `RestTemplate`, Jackson 3, and `@Retryable` built into Spring.

## 5. Databases and SQL

Answers go in a new `Databases.md`.

1. SQL queries: joins, GROUP BY and HAVING, the Nth highest salary, the top earner in each department, and finding duplicates.
2. SQL short answers: WHERE vs HAVING, UNION vs UNION ALL, DELETE vs TRUNCATE vs DROP, and NOT IN vs NOT EXISTS.
3. Database concepts: ACID, indexes, fixing a slow query, connection pools, replication, sharding, and SQL vs NoSQL.

## 6. Backend and system design

Long answers go in [Questions.md](Questions.md), with the short version in InterviewQuestions.md Part 4.

1. Microservices basics: API gateway, service discovery, a database per service, and sync vs async calls.
2. Kafka basics: topics, partitions, consumer groups, message order and delivery guarantees.
3. Production issues: a slow API, high CPU, OutOfMemoryError, and Docker and Kubernetes basics.
4. System design basics: how to structure the answer, load balancers, caching, CAP and queues.
5. Four more designs: ticket booking, checkout with limited stock, a chat app and a news feed.
