# Sorting Streams in Java 8

Runnable code for the article [Sorting Streams in Java 8: sorted(), Reverse, Multiple Fields](https://javahandson.com/sorting-streams-in-java-8/) on javahandson.com.

Every sort in the article is one method here, run against the same seven employees, with a test that pins down the exact output. The code compiles with `--release 8`, so it uses only Java 8 APIs (`Collectors.toList()`, no records).

## Run it

```bash
mvn test                                   # 16 tests
mvn -q compile
java -cp target/classes com.example.sorting.SortingDemo
```

Needs JDK 8 or newer and Maven. Tested on JDK 25 with Maven 3.9.

## What's inside

| File | What it shows |
|---|---|
| [`Employee.java`](src/main/java/com/example/sorting/Employee.java) | name, department (null for a new joiner), salary, joining date |
| [`EmployeeData.java`](src/main/java/com/example/sorting/EmployeeData.java) | Seven employees, with two salary ties and one null department |
| [`EmployeeSorter.java`](src/main/java/com/example/sorting/EmployeeSorter.java) | Natural order, one field, `comparingInt`, `reversed()`, `thenComparing`, three keys with `nullsLast`, dates, top N, case-insensitive, map by value, `List.sort` |
| [`SortingMistakes.java`](src/main/java/com/example/sorting/SortingMistakes.java) | Four bugs that compile fine: `reversed()` at the end of a chain, the `a - b` comparator, a null sort key, ignoring the result of `sorted()` |
| [`SortingDemo.java`](src/main/java/com/example/sorting/SortingDemo.java) | Prints every result |
| [`EmployeeSorterTest.java`](src/test/java/com/example/sorting/EmployeeSorterTest.java) | 12 tests, one per sort, plus stability and "source is unchanged" checks |
| [`SortingMistakesTest.java`](src/test/java/com/example/sorting/SortingMistakesTest.java) | 4 tests that show what each broken version really returns |

## Demo output

```
Original order: [Ravi(IT, 70000), Amit(HR, 50000), Neha(IT, 70000), Kiran(HR, 50000), Pooja(Finance, 85000), Meera(null, 40000), Arjun(IT, 95000)]
1. Names, natural order: [Amit, Arjun, Kiran, Meera, Neha, Pooja, Ravi]
2. By name: [Amit(HR, 50000), Arjun(IT, 95000), Kiran(HR, 50000), Meera(null, 40000), Neha(IT, 70000), Pooja(Finance, 85000), Ravi(IT, 70000)]
3. By salary: [Meera(null, 40000), Amit(HR, 50000), Kiran(HR, 50000), Ravi(IT, 70000), Neha(IT, 70000), Pooja(Finance, 85000), Arjun(IT, 95000)]
4. By salary, highest first: [Arjun(IT, 95000), Pooja(Finance, 85000), Ravi(IT, 70000), Neha(IT, 70000), Amit(HR, 50000), Kiran(HR, 50000), Meera(null, 40000)]
5. Salary highest first, then name: [Arjun(IT, 95000), Pooja(Finance, 85000), Neha(IT, 70000), Ravi(IT, 70000), Amit(HR, 50000), Kiran(HR, 50000), Meera(null, 40000)]
6. Department (nulls last), salary desc, name: [Pooja(Finance, 85000), Amit(HR, 50000), Kiran(HR, 50000), Arjun(IT, 95000), Neha(IT, 70000), Ravi(IT, 70000), Meera(null, 40000)]
7. Newest joiner first: [Meera(null, 40000), Kiran(HR, 50000), Amit(HR, 50000), Ravi(IT, 70000), Neha(IT, 70000), Pooja(Finance, 85000), Arjun(IT, 95000)]
8. Top 3 earners: [Arjun, Pooja, Neha]
9. Case-insensitive: [Amit, Kiran, neha, ravi]
10. Salary bill by department: {IT=235000, HR=100000, Finance=85000}

Mistake 1: reversed() at the end: [Arjun(IT, 95000), Pooja(Finance, 85000), Ravi(IT, 70000), Neha(IT, 70000), Kiran(HR, 50000), Amit(HR, 50000), Meera(null, 40000)]
Mistake 2: (a, b) -> a - b: [2147483647, -2147483648, -10, 0]
Fix 2: Integer::compare: [-2147483648, -10, 0, 2147483647]
Mistake 3: comparing(getDepartment) -> NullPointerException
```

Two things worth spotting in the output:

- **Lines 3 and 4:** Ravi and Neha both earn 70000. Ravi stays ahead of Neha in both the ascending and the descending sort, because `sorted()` is stable for ordered streams and `reversed()` only flips the salary comparison. Line 5 adds `thenComparing(Employee::getName)` so the tie is decided by name instead of by input order.
- **Mistake 1:** putting `reversed()` after `thenComparing` flips the name order too, so Kiran comes before Amit.

## Try it yourself

- Add a `Student` class with marks and sort by marks high to low, then by name.
- Change `topEarners` to return the top earner per department (hint: `groupingBy` + `maxBy`).
- On Java 16+, swap `collect(Collectors.toList())` for `toList()` and note that the result becomes unmodifiable.
