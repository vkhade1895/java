# Databases and SQL

The SQL queries that Java backend interviews ask most, short answers on SQL, and the database concepts behind them. Related answers: isolation levels, locking, the outbox pattern and the N+1 problem are in [Questions.md](Questions.md) (#9, #10, #13 and #15). JPA and the relationships of the example app are in [SpringBootQuestions.md](SpringBootQuestions.md) (Part 5).

- [Part 1: SQL queries](#part-1-sql-queries)
- [Part 2: SQL short answers](#part-2-sql-short-answers)
- [Part 3: Database concepts](#part-3-database-concepts)

---

## Part 1: SQL queries

### The sample tables

Every query below uses these two tables. The data has the cases interviewers like: two people with the same salary, an employee with no department, a department with no employees, managers (a self-reference), and one duplicate row (Ravi, ids 2 and 10).

```sql
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS department;

CREATE TABLE department (
    id   INT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE employee (
    id         INT PRIMARY KEY,
    name       VARCHAR(50) NOT NULL,
    salary     DECIMAL(10, 2) NOT NULL,
    dept_id    INT REFERENCES department (id),   -- can be NULL: no department yet
    manager_id INT REFERENCES employee (id)      -- points to another employee
);

INSERT INTO department (id, name) VALUES (1, 'Engineering'), (2, 'Sales'), (3, 'HR'), (4, 'Legal');

INSERT INTO employee (id, name, salary, dept_id, manager_id) VALUES
    (1,  'Asha',  150000, 1,    NULL),
    (2,  'Ravi',  120000, 1,    1),
    (3,  'Meera', 120000, 1,    1),
    (4,  'John',   90000, 1,    2),
    (5,  'Sara',  110000, 2,    NULL),
    (6,  'Tom',    95000, 2,    5),
    (7,  'Lina',  115000, 2,    5),
    (8,  'Omar',   70000, 3,    NULL),
    (9,  'Zoe',    60000, NULL, 1),
    (10, 'Ravi',  120000, 1,    1);
```

To see the results yourself: start the Spring Boot app, open http://localhost:8080/h2-console, log in with JDBC URL `jdbc:h2:file:~/h2/java-samples` and user `sa`, then paste the script and a query. The two tables sit next to the app's tables, and the app doesn't use them. Run the script again to start from fresh data. All the results below were checked in H2.

### 1. Show each employee with their department name (INNER JOIN)

```sql
SELECT e.name, d.name AS department
FROM employee e
JOIN department d ON d.id = e.dept_id
ORDER BY e.id;
```

9 rows: every employee except Zoe. `JOIN` (INNER JOIN) keeps only the rows that match on both sides, and Zoe has no department.

### 2. Show every employee, even without a department (LEFT JOIN)

```sql
SELECT e.name, d.name AS department
FROM employee e
LEFT JOIN department d ON d.id = e.dept_id
ORDER BY e.id;
```

10 rows. Zoe's department is NULL. `LEFT JOIN` keeps every row of the left table, and fills the right side with NULL when nothing matches.

### 3. Find the departments with no employees

```sql
-- Way 1: LEFT JOIN, then keep the rows where nothing matched
SELECT d.name
FROM department d
LEFT JOIN employee e ON e.dept_id = d.id
WHERE e.id IS NULL;

-- Way 2: NOT EXISTS
SELECT d.name
FROM department d
WHERE NOT EXISTS (SELECT 1 FROM employee e WHERE e.dept_id = d.id);
```

Result: `Legal`.

### 4. Show each employee with their manager's name (self join)

```sql
SELECT e.name AS employee, m.name AS manager
FROM employee e
LEFT JOIN employee m ON m.id = e.manager_id
ORDER BY e.id;
```

The table is joined with itself, using two aliases: `e` for the employee and `m` for the manager. LEFT JOIN keeps Asha, Sara and Omar, who have no manager (NULL).

| employee | manager |
|---|---|
| Asha | NULL |
| Ravi | Asha |
| Meera | Asha |
| John | Ravi |
| Sara | NULL |
| ... | ... |

### 5. Find the employees who earn more than their manager

```sql
SELECT e.name, e.salary, m.name AS manager, m.salary AS manager_salary
FROM employee e
JOIN employee m ON m.id = e.manager_id
WHERE e.salary > m.salary;
```

Result: `Lina, 115000.00, Sara, 110000.00`.

### 6. Count the employees and the average salary in each department (GROUP BY)

```sql
SELECT d.name AS department, COUNT(e.id) AS employees, ROUND(AVG(e.salary), 2) AS avg_salary
FROM department d
LEFT JOIN employee e ON e.dept_id = d.id
GROUP BY d.name
ORDER BY d.name;
```

| department | employees | avg_salary |
|---|---|---|
| Engineering | 5 | 120000.00 |
| HR | 1 | 70000.00 |
| Legal | 0 | NULL |
| Sales | 3 | 106666.67 |

**Trap:** with `COUNT(*)`, Legal shows 1, not 0. `COUNT(*)` counts rows, and the LEFT JOIN made one row for Legal (with NULLs). `COUNT(e.id)` counts only the values that are not NULL.

### 7. Find the departments with more than 2 employees (HAVING)

```sql
SELECT d.name AS department, COUNT(*) AS employees
FROM employee e
JOIN department d ON d.id = e.dept_id
GROUP BY d.name
HAVING COUNT(*) > 2
ORDER BY d.name;
```

Result: `Engineering 5` and `Sales 3`. `WHERE` filters rows before grouping; `HAVING` filters the groups after it.

### 8. Find the second highest salary (and the Nth)

```sql
-- Way 1: the biggest salary that is smaller than the biggest one
SELECT MAX(salary) AS second_highest
FROM employee
WHERE salary < (SELECT MAX(salary) FROM employee);

-- Way 2: sort the distinct salaries, skip 1, take 1. For the Nth highest, use OFFSET N - 1.
SELECT DISTINCT salary
FROM employee
ORDER BY salary DESC
LIMIT 1 OFFSET 1;

-- Way 3: DENSE_RANK gives equal salaries the same rank. For the Nth highest, use rnk = N.
SELECT DISTINCT salary
FROM (SELECT salary, DENSE_RANK() OVER (ORDER BY salary DESC) AS rnk FROM employee) ranked
WHERE rnk = 2;
```

All three give `120000.00`.
- **Trap:** without `DISTINCT`, the third highest (`LIMIT 1 OFFSET 2`) gives 120000 again, because three people earn 120000. With `DISTINCT` it gives the right answer, 115000.
- **Who earns it:** `SELECT name FROM employee WHERE salary = (<one of the queries above>)` gives Ravi, Meera and Ravi.
- **Other databases:** `LIMIT ... OFFSET` works in MySQL, PostgreSQL and H2. The SQL standard (and Oracle 12c and later) writes `OFFSET 1 ROWS FETCH NEXT 1 ROWS ONLY`. SQL Server uses `TOP` or `OFFSET ... FETCH`.
- **Java twin:** [NthHighestSalary](../java/streams/NthHighestSalary.java) does the same with streams.

### 9. ROW_NUMBER vs RANK vs DENSE_RANK

```sql
SELECT name, salary,
       ROW_NUMBER() OVER (ORDER BY salary DESC, id) AS row_num,
       RANK()       OVER (ORDER BY salary DESC)     AS rnk,
       DENSE_RANK() OVER (ORDER BY salary DESC)     AS dense_rnk
FROM employee
ORDER BY salary DESC, id;
```

| name | salary | row_num | rnk | dense_rnk |
|---|---|---|---|---|
| Asha | 150000 | 1 | 1 | 1 |
| Ravi | 120000 | 2 | 2 | 2 |
| Meera | 120000 | 3 | 2 | 2 |
| Ravi | 120000 | 4 | 2 | 2 |
| Lina | 115000 | 5 | 5 | 3 |
| Sara | 110000 | 6 | 6 | 4 |

- **ROW_NUMBER:** 1, 2, 3, 4, ... always different, even for equal salaries.
- **RANK:** equal values share a rank, then it skips: 1, 2, 2, 2, 5.
- **DENSE_RANK:** equal values share a rank, with no gaps: 1, 2, 2, 2, 3. That's why it is used for the "Nth highest".
- `OVER (...)` makes these **window functions**: they work over a group of rows but keep every row, unlike GROUP BY.

### 10. Find the top earner in each department

```sql
-- Way 1: a window function. PARTITION BY restarts the ranking in each department.
WITH ranked AS (
    SELECT d.name AS department, e.name, e.salary,
           RANK() OVER (PARTITION BY e.dept_id ORDER BY e.salary DESC) AS rnk
    FROM employee e
    JOIN department d ON d.id = e.dept_id
)
SELECT department, name, salary
FROM ranked
WHERE rnk = 1
ORDER BY department;

-- Way 2: join with the biggest salary of each department
SELECT d.name AS department, e.name, e.salary
FROM employee e
JOIN department d ON d.id = e.dept_id
JOIN (SELECT dept_id, MAX(salary) AS max_salary FROM employee GROUP BY dept_id) best
     ON best.dept_id = e.dept_id AND best.max_salary = e.salary
ORDER BY department;
```

| department | name | salary |
|---|---|---|
| Engineering | Asha | 150000.00 |
| HR | Omar | 70000.00 |
| Sales | Lina | 115000.00 |

- If two people share the top salary, both are shown. To get exactly one per department, use `ROW_NUMBER()`.
- For the **top 3 in each department**, use `DENSE_RANK() ... <= 3`.
- `WITH ... AS (...)` is a **CTE** (common table expression): a named subquery that makes long queries easier to read.
- **Java twin:** [HighestPaidByDepartment](../java/streams/HighestPaidByDepartment.java).

### 11. Find the employees who earn more than their department's average (correlated subquery)

```sql
SELECT e.name, e.salary
FROM employee e
WHERE e.salary > (SELECT AVG(e2.salary) FROM employee e2 WHERE e2.dept_id = e.dept_id)
ORDER BY e.id;
```

Result: Asha (150000, average 120000), Sara (110000) and Lina (115000, average 106666.67). The inner query uses `e.dept_id` from the outer query, so it runs again for each employee. That's a **correlated subquery**. Zoe has no department, so her average is NULL, and a comparison with NULL is never true.

### 12. Find duplicate rows

```sql
SELECT name, salary, dept_id, COUNT(*) AS copies
FROM employee
GROUP BY name, salary, dept_id
HAVING COUNT(*) > 1;
```

Result: `Ravi, 120000.00, 1, 2`. Group by the columns that should be unique together, and keep the groups with more than one row.

### 13. The NOT IN trap with NULL

"Find the employees who are not managers":

```sql
-- Wrong: returns no rows at all
SELECT name FROM employee WHERE id NOT IN (SELECT manager_id FROM employee);

-- Right
SELECT e.name
FROM employee e
WHERE NOT EXISTS (SELECT 1 FROM employee x WHERE x.manager_id = e.id)
ORDER BY e.id;
```

The right one gives Meera, John, Tom, Lina, Omar, Zoe and Ravi (id 10). The wrong one returns nothing, because the `manager_id` list contains NULL. `id NOT IN (1, 2, NULL)` means `id <> 1 AND id <> 2 AND id <> NULL`, and a comparison with NULL is never true. Use `NOT EXISTS`, or add `WHERE manager_id IS NOT NULL` to the subquery.

### 14. Delete the duplicates, and keep the row with the lowest id

Run this one last: it changes the data the other queries use.

```sql
DELETE FROM employee
WHERE id NOT IN (SELECT MIN(id) FROM employee GROUP BY name, salary, dept_id);
```

It deletes Ravi with id 10, so 9 rows are left. To stop new duplicates, add a UNIQUE constraint on those columns.
- **MySQL** doesn't let a DELETE read the same table in a subquery (error 1093). Wrap it: `... NOT IN (SELECT id FROM (SELECT MIN(id) AS id FROM employee GROUP BY ...) kept)`.

---

## Part 2: SQL short answers

### 1. In what order does the database run a query?

**Answer:** `FROM` and `JOIN` → `WHERE` → `GROUP BY` → `HAVING` → `SELECT` → `DISTINCT` → `ORDER BY` → `LIMIT`. So `WHERE` can't use an alias defined in `SELECT` (it runs before it), but `ORDER BY` can.

### 2. WHERE vs HAVING?

**Answer:** `WHERE` filters rows before they are grouped, and can't use `COUNT` or `SUM`. `HAVING` filters groups after `GROUP BY`, and can use them. Put conditions in `WHERE` when you can: fewer rows to group means a faster query.

### 3. What kinds of JOIN are there?

**Answer:**
- **INNER JOIN:** only rows that match on both sides.
- **LEFT JOIN:** every row of the left table, with NULLs when the right side has no match. (**RIGHT JOIN** is the mirror image.)
- **FULL OUTER JOIN:** every row of both tables. (MySQL doesn't have it: use LEFT JOIN UNION RIGHT JOIN.)
- **CROSS JOIN:** every row with every row (10 employees × 4 departments = 40 rows).
- **Self join:** a table joined with itself, like employee and manager (query 4).

### 4. UNION vs UNION ALL?

**Answer:** Both stack the results of two queries with the same columns. `UNION` removes duplicate rows, which needs a sort or a hash, so it is slower. `UNION ALL` keeps every row. Use `UNION ALL` unless you need to remove duplicates.

### 5. DELETE vs TRUNCATE vs DROP?

**Answer:**
- **DELETE:** removes the rows you choose (`WHERE`), one by one. It can be rolled back, and runs triggers.
- **TRUNCATE:** removes all rows at once. Much faster, with no `WHERE`. Usually resets the auto-increment. In MySQL and Oracle it can't be rolled back.
- **DROP:** removes the whole table: rows, structure and indexes.

### 6. COUNT(*) vs COUNT(column) vs COUNT(DISTINCT column)?

**Answer:** `COUNT(*)` counts rows. `COUNT(column)` counts the values that are not NULL. `COUNT(DISTINCT column)` counts the different values that are not NULL. See the trap in query 6.

### 7. Primary key vs unique key vs foreign key?

**Answer:**
- **Primary key:** identifies each row. Unique and NOT NULL, one per table. In MySQL (InnoDB) and SQL Server, the table is stored in primary key order (the clustered index).
- **Unique key:** no two rows can have the same value. A table can have many, and in most databases they allow NULL.
- **Foreign key:** a column that must match a primary key in another table (`employee.dept_id` → `department.id`). It stops orphans. `ON DELETE CASCADE` deletes the child rows with the parent.

### 8. NOT IN vs NOT EXISTS?

**Answer:** They give the same result until the subquery returns a NULL: then `NOT IN` returns no rows (query 13). `NOT EXISTS` handles NULL correctly, and stops at the first match. Prefer `NOT EXISTS`.

### 9. Subquery vs correlated subquery vs CTE?

**Answer:**
- **Subquery:** a query inside another query. It runs once (query 8, way 1).
- **Correlated subquery:** uses a value from the outer query, so it runs once per outer row (query 11). Often rewritten as a JOIN.
- **CTE** (`WITH name AS (...)`): a named subquery at the top. Easier to read, and a CTE can be used more than once (query 10).

### 10. How does NULL behave?

**Answer:** NULL means "unknown". Any comparison with NULL (`= NULL`, `<> NULL`) is neither true nor false, so the row is not kept. Use `IS NULL` and `IS NOT NULL`. `COALESCE(dept_id, 0)` replaces NULL with a value. `COUNT(column)`, `SUM` and `AVG` skip NULLs.

---

## Part 3: Database concepts

### 1. What does ACID mean?

**Answer:** The four promises of a transaction. Example: move 100 from account A to account B.
- **Atomicity:** all or nothing. If adding to B fails, taking from A is undone too.
- **Consistency:** the rules (constraints, foreign keys) hold before and after.
- **Isolation:** transactions running at the same time don't see each other's half-finished work. How much they see depends on the isolation level ([Questions.md](Questions.md) #9).
- **Durability:** once committed, the change survives a crash. It is written to the log on disk first.

### 2. What is normalization?

**Answer:** Splitting data into tables so each fact is stored once, which avoids update mistakes.
- **1NF:** one value per cell, with no lists in a column.
- **2NF:** every column depends on the whole primary key, not on part of it.
- **3NF:** no column depends on another non-key column. Example: the department name lives in `department`, not copied into every employee row.
- **Denormalization:** copying some data on purpose to avoid joins in read-heavy systems, like reports. Faster reads, but every copy must be updated.

### 3. What is an index, and when is it not used?

**Answer:**
- An index is like the index at the back of a book: a sorted structure (usually a B-tree) that finds rows without reading the whole table. O(log n) instead of O(n).
- **The cost:** every INSERT, UPDATE and DELETE also updates the index, and it takes disk space. Don't index every column.
- **Clustered index** (MySQL InnoDB, SQL Server): the table itself is stored in this order, usually the primary key's, so there is only one. **Non-clustered:** a separate structure that points to the rows.
- **Composite index** on `(dept_id, salary)`: works for `WHERE dept_id = ?` and for `WHERE dept_id = ? AND salary > ?`, but not for `WHERE salary > ?` alone (the **leftmost prefix** rule).
- **Covering index:** has every column the query needs, so the table isn't read at all.
- **When the index is not used:** a function on the column (`WHERE UPPER(name) = 'RAVI'`), `LIKE '%avi'` (a wildcard at the start), a type mismatch, or a column with few different values (like a status), where reading the table is cheaper.
- The example app has one: `@Index(name = "idx_products_name", columnList = "name")` on [Product](../java/springboot/entity/Product.java). Its search (`?name=lap`) can't use it, though: it runs `upper(name) like '%LAP%'`, a function on the column and a wildcard at the start. An exact match like `where name = ?` would use it.

### 4. How do you find and fix a slow query?

**Answer:**
1. **Find it:** the slow query log, your monitoring tool, or Hibernate's SQL log.
2. **Read the plan:** `EXPLAIN` (or `EXPLAIN ANALYZE` in PostgreSQL) shows whether it reads the whole table (a full scan) or uses an index.
3. **Fix it:** add the right index; select only the columns you need (no `SELECT *`); avoid functions on indexed columns; fix N+1 ([Questions.md](Questions.md) #15).
4. **Paging:** `OFFSET 100000` still reads and skips 100,000 rows. **Keyset paging** is faster: `WHERE id > :lastSeenId ORDER BY id LIMIT 20`.
5. Keep transactions short, so locks are held for less time.

### 5. What is a connection pool?

**Answer:** Opening a database connection is slow, so the app keeps a few open connections and reuses them. Spring Boot uses **HikariCP** (default size: 10). Bigger isn't better: the database can only run a few queries at once per CPU core. If every connection is busy, requests wait, then fail with "Connection is not available, request timed out". The usual cause is slow queries or long transactions, not too small a pool.

### 6. What are replication and sharding?

**Answer:**
- **Replication:** copies of the same database. Writes go to the primary; reads can go to the replicas. A replica can be a little behind (replication lag), so a user may not see their own change right away. Read from the primary just after a write.
- **Partitioning:** splitting one big table into parts (for example by month) inside the same database.
- **Sharding:** splitting the data across several databases by a **shard key** (for example the customer id). It scales writes, but queries across shards and joins get hard, and a bad key makes one "hot" shard do all the work.

### 7. SQL vs NoSQL?

**Answer:**
- **SQL** (PostgreSQL, MySQL, Oracle): tables with a fixed structure, joins and ACID transactions. The default choice for business data like orders and payments.
- **NoSQL**, four main kinds:
  - **Key-value** (Redis): very fast lookups by key, for caches and sessions.
  - **Document** (MongoDB): JSON documents with a flexible structure.
  - **Wide-column** (Cassandra): huge write volumes spread over many servers.
  - **Graph** (Neo4j): relationships, like social networks.
- NoSQL databases often give up joins and strong consistency to scale out more easily (BASE: "basically available, soft state, eventually consistent").

### 8. What causes a database deadlock?

**Answer:** Transaction 1 locks row A and waits for row B; transaction 2 locks row B and waits for row A. The database notices, cancels one of them, and it gets an error. Fixes: always lock rows in the same order (for example by id), keep transactions short, and retry the cancelled one. The same idea in Java: [DeadlockDemo](../java/concurrency/DeadlockDemo.java).

### 9. Optimistic vs pessimistic locking?

**Answer:**
- **Optimistic:** no lock. A version column is checked on update (`@Version`), and the update fails if someone changed the row first. Good when conflicts are rare. See [SpringBootQuestions.md](SpringBootQuestions.md) #28.
- **Pessimistic:** lock the row while you work on it (`SELECT ... FOR UPDATE`). Others wait. Good when conflicts are common, like the stock of a best-selling item.
- More: [Questions.md](Questions.md) #10.

### 10. How do you change the database structure without downtime?

**Answer:**
- Keep the changes in versioned scripts with **Flyway** or **Liquibase**. They run in order at startup and are saved in git.
- Use **expand and contract**, so the old and the new versions of the app both work while you deploy:
  1. Add the new column (as nullable).
  2. Deploy code that writes both the old and the new column.
  3. Copy the old data across.
  4. Deploy code that reads the new column.
  5. Drop the old column.
- Never rename or drop a column in the same release that stops using it.
