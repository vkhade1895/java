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
    ("oop", "Object-oriented basics: inheritance, overriding, abstract classes, overloading, immutable classes, generics"),
    ("functional", "Java 8 interfaces: default and static methods, functional interfaces, lambdas, method references"),
    ("modern", "Newer Java (10 to 21): var, switch expressions, text blocks, records, sealed interfaces, pattern matching, sequenced collections"),
    ("streams", "Stream API: reduce, groupingBy, flatMap, sorting maps, employee examples"),
    ("arrays", "Array problems (including the spiral matrix)"),
    ("strings", "String problems"),
    ("datastructures", "Stacks, queues, linked lists, trees, LRU caches, and changing a list while looping"),
    ("numbers", "Number problems: reverse digits, rounding, prime, palindrome, Armstrong, factorial, Fibonacci"),
    ("concurrency", "Threads: CompletableFuture, virtual threads, locks and deadlock, wait and notify, latches and barriers"),
    ("exceptions", "try / catch / finally, try-with-resources and custom exceptions"),
    ("design", "SOLID principles, and the Singleton and Builder patterns"),
    ("springboot", "A small Spring Boot 4.2 app: a products REST API with JPA relationships, an H2 database saved in a file, validation, error handling, Swagger docs and the @Transactional traps"),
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
out.append("## Swagger (API docs)\n")
out.append("With the app running, open http://localhost:8080/swagger-ui.html to read and try every endpoint. "
           "The spec is at http://localhost:8080/v3/api-docs. A copy is saved in [openapi.yaml](openapi.yaml), "
           "and `mvn verify` saves it again each time.\n")
out.append("## How to run the tests\n")
out.append("Run these in the `Java8Samples` folder. In IntelliJ you can also open a test class "
           "(like `ProductApiIT` or `CucumberIT`) and click the green Run arrow.\n")
out.append("1. The fast tests (unit and slice tests: the classes that end in `Test`):\n")
out.append("```bash\nmvn test\n```\n")
out.append("2. All the tests: the fast tests, the integration tests and the BDD tests:\n")
out.append("```bash\nmvn verify\n```\n")
out.append("3. Only the integration tests (`ProductApiIT`, `CategoryApiIT` and `HelloAndApiDocsIT`). "
           "The fast tests run first:\n")
out.append("```bash\nmvn verify -Dit.test='*Api*IT'\n```\n")
out.append("4. Only the BDD tests (the `.feature` files in `src/test/resources/features`). "
           "The fast tests run first:\n")
out.append("```bash\nmvn verify -Dit.test=CucumberIT\n```\n")
out.append("The BDD report is saved in `target/cucumber-report.html`: open it in a browser.\n")
out.append("- **Unit and slice tests** check one class, or one layer, with mocks or an in-memory database.")
out.append("- **Integration tests** start the real app with an in-memory database and send real HTTP "
           "requests to every endpoint, for every success and error answer.")
out.append("- **BDD tests** check the same things, written as plain-English examples "
           "(Given / When / Then) that anyone can read.\n")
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

open(os.path.join(module, "README.md"), "w", encoding="utf-8").write("\n".join(out))
print(f"README.md written with {total} classes")
