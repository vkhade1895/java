# Roadmap (TODO list)

What to add next, so this project answers the Java, Spring Boot and technical interview questions asked most. Same style as now: one concept or one problem per class with a `main` you can run, and short answers in the notes files.

Last updated: 1 Dec 2026.

## Status

| # | Section | Status |
|---|---|---|
| 1 | Core Java | **Done** |
| 2 | Design patterns and low-level design | **Done** |
| 3 | Coding problems | To do |
| 4 | Spring Boot | **Done** |
| 5 | Databases and SQL | **Done** |
| 6 | Backend and system design | To do |
| 7 | Small fixes | **Done** |
| 8 | More Spring Boot | **Done** |
| - | Integration tests, BDD tests and Swagger | **Done** |
| - | Spring Security, a filter and an interceptor | **Done** |

## Next steps, in this order

1. **Coding problems** (section 3): the coding patterns the project doesn't have yet.
2. **Backend and system design** (section 6): notes only.

Rules for every step:

- New answers link to existing ones instead of repeating them.
- New numbers carry on from the last ones: Q134, C81, A29 and S7 (InterviewQuestions.md), and 54 (SpringBootQuestions.md).

---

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
10. More classics: `strings/StringCompression` ("aaabbc" becomes "a3b2c1"), `arrays/MajorityElement` and `arrays/LongestConsecutiveSequence`.
11. Add the time and space (Big-O) to every solution. 45 of the 57 problem classes don't have it yet.

## 6. Backend and system design

Long answers go in [Questions.md](Questions.md), with the short version in InterviewQuestions.md Part 4.

1. Microservices basics: API gateway, service discovery, a database per service, and sync vs async calls.
2. Kafka basics: topics, partitions, consumer groups, message order and delivery guarantees.
3. Production issues: a slow API, high CPU, OutOfMemoryError, and Docker and Kubernetes basics.
4. System design basics: how to structure the answer, load balancers, caching, CAP and queues.
5. Four more designs: ticket booking, checkout with limited stock, a chat app and a news feed.

---

## Done

### 1. Core Java (done 1 Dec 2026)

- 13 new classes: `datastructures/HashMapInternals` and `MyHashMap`, `oop/PassByValue`, `InitializationOrder`, `ComparableVsComparator` and `CustomAnnotation`, `strings/StringPool`, `concurrency/ThreadBasics`, `ThreadPoolDemo` and `ConcurrentMapCounting`, `exceptions/ExceptionChaining`, `functional/OptionalBestPractices` and `modern/DateTimeDemo`.
- 27 new answers in [InterviewQuestions.md](InterviewQuestions.md), Q98 to Q124: sections 1.15 (core language basics), 1.16 (collections and threads, in depth) and 1.17 (Optional, dates and the JVM).

### 2. Design patterns and low-level design (done 1 Dec 2026)

- 8 new classes in `design`: Factory, Observer, Decorator, Template Method and Proxy patterns, `BreakingSingletons`, `RateLimiter` and `ParkingLot`.
- InterviewQuestions.md section 1.18: one table of all the patterns, and Q125 to Q133. Part 2 "Low-level design": how to answer, plus C79 (rate limiter) and C80 (parking lot).

### 7. Small fixes, second round (done 1 Dec 2026)

- Q97 (what's inside pom.xml) and Questions.md #25 are up to date.
- The feature files are linked from SpringBootQuestions.md, and the README lists the test classes too.
- A 409 answer for `DataIntegrityViolationException`, and a unit test for the 500 and 409 answers (`GlobalExceptionHandlerTest`).

### 8. More Spring Boot (done 1 Dec 2026)

- Paging and sorting: `GET /api/products/paged`, with a 400 answer for an unknown sort field.
- Caching: `@Cacheable` and `@CacheEvict` in ProductService (`config/CacheConfig`, `ProductCacheTest`).
- Two more `@Transactional` traps: `REQUIRES_NEW` and "rollback-only" (`InnerTransactionService`, `TransactionTrapsTest`).
- AOP: `aop/LogExecutionTime` and `aop/LogExecutionTimeAspect`, with a test.
- Answers 49 to 53 in [SpringBootQuestions.md](SpringBootQuestions.md): paging, caching, AOP, `@Async` and `@Scheduled`, and mock vs stub vs spy.

### 4. Spring Boot (done 26 Nov 2026)

- A small products REST API in the `springboot` package: controller, service, repository, entity, dto, exception and config.
- All four common database relationships: one-to-many, many-to-one, one-to-one and many-to-many.
- An H2 database saved in a file, so the data stays after a restart.
- Validation, one global error handler, the `@Transactional` traps, and 17 tests.
- Answers and a guide to the app: [SpringBootQuestions.md](SpringBootQuestions.md).

### 5. Databases and SQL (done 26 Nov 2026)

- 14 classic SQL queries with their results, SQL short answers, and database concepts: [Databases.md](Databases.md).

### 7. Small fixes, first round (done 30 Nov 2026)

- The README builder is saved in `Java8Samples/scripts/make_readme.py`. After you add a class, run `python3 scripts/make_readme.py` in the `Java8Samples` folder to rebuild the README tables.
- InterviewQuestions.md and Questions.md now link to [SpringBootQuestions.md](SpringBootQuestions.md) and [Databases.md](Databases.md).
- A short README in the top folder of the repo, so GitHub shows it on the front page.

### Integration tests, BDD tests and Swagger (done 1 Dec 2026)

- 40 integration tests (`src/test/java/springboot/it`) and 52 BDD scenarios (`src/test/resources/features`) for every endpoint and every error answer.
- A Swagger UI at http://localhost:8080/swagger-ui.html, and the spec saved in `Java8Samples/openapi.yaml`.
- How to run them: see "How to run the tests" in the [README](../../../README.md#how-to-run-the-tests).

### Spring Security, a filter and an interceptor (done 1 Dec 2026)

- Spring Security with HTTP Basic and two demo users (`admin` / `admin123`, `user` / `user123`): reading is open, changing data needs a login, and 401 vs 403 answers in the ProblemDetail format. See `config/SecurityConfig`.
- A URL rule (only ADMIN creates categories) and a method rule (`@PreAuthorize`: only ADMIN deletes products).
- `web/RequestIdFilter` (a request id in a header and in every log line) and `web/ControllerLoggingInterceptor` (names the controller method).
- 14 more integration tests and 12 more BDD scenarios. The README explains it all under "Security (login)" and "Filters and interceptors".
