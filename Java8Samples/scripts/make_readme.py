"""Build Java8Samples/README.md from the Javadoc header of every class (summary, keywords, dates, old name).

Run it after you add or change a class, from the Java8Samples folder:

    python3 scripts/make_readme.py

A new package also needs a line in PACKAGES below.
"""
import os
import re
import sys

# The Java8Samples folder: the folder above this script, or the first argument if one is given
module = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = os.path.join(module, "src", "main", "java")

PACKAGES = [
    ("oop", "Object-oriented basics: inheritance, overriding, abstract classes, overloading, immutable classes, generics, pass-by-value, initialization order, Comparable vs Comparator, custom annotations"),
    ("functional", "Java 8 interfaces: default and static methods, functional interfaces, lambdas, method references, Optional done right"),
    ("modern", "Newer Java (10 to 21): var, switch expressions, text blocks, records, sealed interfaces, pattern matching, sequenced collections, and dates with java.time (from Java 8)"),
    ("streams", "Stream API: reduce, groupingBy, flatMap, sorting maps, employee examples"),
    ("arrays", "Array problems (including the spiral matrix)"),
    ("strings", "String problems, and the String pool"),
    ("datastructures", "Stacks, queues, linked lists, trees, LRU caches, HashMap internals and your own HashMap, and changing a list while looping"),
    ("numbers", "Number problems: reverse digits, rounding, prime, palindrome, Armstrong, factorial, Fibonacci"),
    ("concurrency", "Threads: thread basics, thread pools and rejection, CompletableFuture, virtual threads, locks and deadlock, wait and notify, latches and barriers, counting with ConcurrentHashMap"),
    ("exceptions", "try / catch / finally, try-with-resources, custom exceptions and exception chaining"),
    ("design", "SOLID principles, design patterns (Singleton, Builder, Factory, Observer, Decorator, Template Method, Proxy) and low-level design (a rate limiter and a parking lot)"),
    ("springboot", "A small Spring Boot 4.2 app: a products REST API with JPA relationships, an H2 database saved in a file, validation, error handling, Spring Security, a filter and an interceptor, paging, caching, AOP, Swagger docs and the @Transactional traps"),
    ("model", "Shared records used by the employee examples"),
]


def clean(s):
    s = re.sub(r"\{@link #([^}]*)\}", r"`\1`", s)                 # {@link #m1()} -> `m1()`
    s = re.sub(r"\{@link ([^}#]*)#([^}]*)\}", r"`\1.\2`", s)      # {@link Shape#m1()} -> `Shape.m1()`
    s = re.sub(r"\{@(?:code|link) ([^}]*)\}", r"`\1`", s)         # keep code (and generics) in backticks
    s = s.replace("<ol>", "").replace("</ol>", "")
    number = [0]

    def item(_):
        number[0] += 1
        return f" ({number[0]}) "

    s = re.sub(r"<li>", item, s)
    s = re.sub(r"</?(p|li|ul)>", "", s)
    return " ".join(s.split())


def java_files(name):
    """The .java files of a package and its sub-packages, as paths relative to the package."""
    root = os.path.join(src, name)
    found = []
    for folder, _, files in os.walk(root):
        for f in files:
            if f.endswith(".java"):
                found.append(os.path.relpath(os.path.join(folder, f), root))
    # classes of the package itself first, then each sub-package
    return sorted(found, key=lambda rel: (os.path.dirname(rel) != "", rel))


def header(path):
    text = open(path, encoding="utf-8").read()
    doc = re.search(r"/\*\*(.*?)\*/", text, re.S).group(1)
    lines = [re.sub(r"^\s*\* ?", "", l) for l in doc.strip("\n").split("\n")]
    paragraphs, cur = [], []
    for l in lines:
        if l.strip() == "":
            if cur:
                paragraphs.append(" ".join(cur))
                cur = []
        else:
            cur.append(l.strip())
    if cur:
        paragraphs.append(" ".join(cur))
    summary = clean(paragraphs[0])
    keywords = next(clean(p)[len("Keywords:"):].strip().rstrip(".") for p in paragraphs if p.startswith("<p>Keywords:"))
    written = next(clean(p) for p in paragraphs if p.startswith("<p>First written:"))
    dates = ", ".join(re.findall(r"\d{4}-\d{2}-\d{2}", written))
    old = re.search(r"old location: (.*)\)\.?$", written)
    old = old.group(1) if old else "-"
    return summary, keywords, dates, old


out = []
out.append("# Java Samples\n")
out.append("Small Java 21 programs for interview practice. Each class covers one concept or one coding "
           "problem, and most have a `main` method you can run.\n")
out.append("- Study notes: [InterviewQuestions.md](src/main/resources/InterviewQuestions.md), "
           "[Questions.md](src/main/resources/Questions.md) (concepts and system design), "
           "[JavaVersions.md](src/main/resources/JavaVersions.md) (Java 8 vs 11 vs 17 vs 21 vs 25), "
           "[SpringBootQuestions.md](src/main/resources/SpringBootQuestions.md) (Spring Boot, and a guide to the example app) and "
           "[Databases.md](src/main/resources/Databases.md) (SQL queries and database concepts).")
out.append("- Every class starts with a short comment: what it does, **Keywords** to search for, and "
           "**First written** (the date of the first git commit that contains the code).")
out.append("- The tables below are built from those comments. \"Old name\" is where the code lived before "
           "the clean-up on 2026-11-23. After you add a class, rebuild them with "
           "`python3 scripts/make_readme.py` (run it in the `Java8Samples` folder).\n")
out.append("## How to run\n")
out.append("In IntelliJ, open a class and click the green Run arrow next to `main`. "
           "From a terminal, in the `Java8Samples` folder:\n")
out.append("```bash\nmvn -q compile\njava -cp target/classes arrays.TwoSum\n```\n")
out.append("To start the Spring Boot app, run `JavaSamplesApplication` in IntelliJ, or from a "
           "terminal in the `Java8Samples` folder:\n")
out.append("```bash\nmvn spring-boot:run\n```\n")
out.append("Then open http://localhost:8080/api/products. Stop the app with Ctrl+C.\n")
out.append("- The dev profile is on by default: it adds sample data the first time, prints the SQL and turns on "
           "the H2 console at http://localhost:8080/h2-console.")
out.append("- The data is saved in `~/h2/java-samples.mv.db` in your home folder, so it is still there after a "
           "restart. Delete that file to start again.")
out.append("- All the endpoints, with curl examples, are in "
           "[SpringBootQuestions.md](src/main/resources/SpringBootQuestions.md#the-example-app).\n")
out.append("## Security (login)\n")
out.append("The app uses Spring Security. Anyone can read the data. To change it, you log in with one of "
           "two demo users:\n")
out.append("| User | Password | Role | May do |")
out.append("|---|---|---|---|")
out.append("| (nobody) | | | Read: every `GET` under `/api`, plus `/hello`, Swagger and the H2 console |")
out.append("| `user` | `user123` | USER | Also create and change products |")
out.append("| `admin` | `admin123` | ADMIN | Everything, also create categories and delete products |")
out.append("")
out.append("- No login, or a wrong password: **401 Unauthorized**.")
out.append("- Logged in, but not allowed: **403 Forbidden**.")
out.append("- With curl, add `-u user:password`. In the Swagger UI, click **Authorize** and log in.")
out.append("- The rules are in [SecurityConfig](src/main/java/springboot/config/SecurityConfig.java).\n")
out.append("For example, create a category as admin:\n")
out.append("```bash\ncurl -i -u admin:admin123 -X POST http://localhost:8080/api/categories "
           "-H \"Content-Type: application/json\" -d '{\"name\":\"Toys\"}'\n```\n")
out.append("## Filters and interceptors\n")
out.append("Both run code around a request, at different places:\n")
out.append("```\nrequest -> RequestIdFilter -> Spring Security -> DispatcherServlet -> ControllerLoggingInterceptor -> controller\n```\n")
out.append("- **[RequestIdFilter](src/main/java/springboot/web/RequestIdFilter.java)** (a filter) runs for "
           "every request, first. It gives the request an id, sends it back in the `X-Request-Id` header, "
           "adds it to every log line, and logs how long the request took.")
out.append("- **[ControllerLoggingInterceptor](src/main/java/springboot/web/ControllerLoggingInterceptor.java)** "
           "(an interceptor) runs only for `/api/...` requests that get past the security filters. It "
           "names the controller method in the `X-Handled-By` header, and logs how long the controller took.")
out.append("- A request that a URL rule in SecurityConfig rejects (401 or 403) gets a request id, but never "
           "reaches the interceptor. A 403 from `@PreAuthorize` (when `user` deletes a product) comes later, "
           "from the service, so the interceptor has already run.\n")
out.append("See both headers:\n")
out.append("```bash\ncurl -i http://localhost:8080/api/products\n```\n")
out.append("## Swagger (API docs)\n")
out.append("With the app running, open http://localhost:8080/swagger-ui.html to read and try every endpoint. "
           "The spec is at http://localhost:8080/v3/api-docs. A copy is saved in [openapi.yaml](openapi.yaml), "
           "and `mvn verify` saves it again each time.\n")
out.append("## How to run the tests\n")
out.append("Run these in the `Java8Samples` folder. In IntelliJ you can also open a test class "
           "(like `ProductApiIT` or `CucumberIT`) and click the green Run arrow.\n")
out.append("1. The fast tests: the classes that end in `Test` (unit tests, slice tests and a few "
           "`@SpringBootTest` tests with no web server):\n")
out.append("```bash\nmvn test\n```\n")
out.append("2. All the tests: the fast tests, the integration tests and the BDD tests:\n")
out.append("```bash\nmvn verify\n```\n")
out.append("3. Only the integration tests (the classes in `src/test/java/springboot/it`). "
           "The fast tests run first:\n")
out.append("```bash\nmvn verify -Dit.test='*IT,!CucumberIT'\n```\n")
out.append("4. Only the BDD tests (the `.feature` files in `src/test/resources/features`). "
           "The fast tests run first:\n")
out.append("```bash\nmvn verify -Dit.test=CucumberIT\n```\n")
out.append("- **Fast tests** check one class, or one layer, with mocks or an in-memory database. "
           "A few (`@SpringBootTest`) start the whole app, but no web server.")
out.append("- **Integration tests** start the real app with an in-memory database and send real HTTP "
           "requests to every endpoint, for every success and error answer.")
out.append("- **BDD tests** check the same things, written as plain-English examples "
           "(Given / When / Then) that anyone can read.\n")
out.append("### Where the reports are\n")
out.append("Every run saves its reports in `target`, Maven's build folder. Git ignores this folder, "
           "and `mvn clean` deletes it.\n")
out.append("- `target/cucumber-reports/cucumber.html`: the BDD report. Open it in a browser.")
out.append("- `target/cucumber-reports/cucumber.json`: the same BDD results as data, for CI tools "
           "(like Jenkins) that draw their own report pages.")
out.append("- `target/surefire-reports`: the results of the fast tests (`mvn test`).")
out.append("- `target/failsafe-reports`: the results of the integration and BDD tests (`mvn verify`).\n")
out.append("## Packages\n")
out.append("| Package | What's inside |")
out.append("|---|---|")
for name, desc in PACKAGES:
    count = len(java_files(name))
    out.append(f"| [`{name}`](#{name}) | {desc} ({count} {'class' if count == 1 else 'classes'}) |")
out.append("")
out.append("## All classes\n")
total = 0
for name, desc in PACKAGES:
    out.append(f"### {name}\n")
    out.append("| Class | What it shows | Keywords | First written | Old name |")
    out.append("|---|---|---|---|---|")
    for rel in java_files(name):
        summary, keywords, dates, old = header(os.path.join(src, name, rel))
        cls = rel[:-5].replace(os.sep, ".")      # controller/ProductController -> controller.ProductController
        out.append(f"| [{cls}](src/main/java/{name}/{rel}) | {summary} | {keywords} | {dates} | {old} |")
        total += 1
    out.append("")

# The test classes, in one table. They have the same header comment as the other classes.
test_src = os.path.join(module, "src", "test", "java")
tests = 0
out.append("## Test classes\n")
out.append("The tests are in `src/test/java`. Classes that end in `Test` are fast tests (`mvn test`); "
           "classes that end in `IT` are integration and BDD tests (`mvn verify`). The BDD scenarios are "
           "the `.feature` files in `src/test/resources/features`.\n")
out.append("| Class | What it shows | Keywords | First written |")
out.append("|---|---|---|---|")
for folder, _, files in sorted(os.walk(test_src)):
    for f in sorted(files):
        if not f.endswith(".java"):
            continue
        rel = os.path.relpath(os.path.join(folder, f), test_src)
        summary, keywords, dates, _ = header(os.path.join(test_src, rel))
        cls = rel[:-5].replace(os.sep, ".")       # springboot/it/ProductApiIT -> springboot.it.ProductApiIT
        out.append(f"| [{cls}](src/test/java/{rel}) | {summary} | {keywords} | {dates} |")
        tests += 1
out.append("")

open(os.path.join(module, "README.md"), "w", encoding="utf-8").write("\n".join(out))
print(f"README.md written with {total} classes and {tests} test classes")
