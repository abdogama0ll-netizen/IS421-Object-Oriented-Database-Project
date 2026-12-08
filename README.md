# IS421: Object Oriented Database Project

A small library management system built with **Java** and **ObjectDB** (the object database
accessed through JPA). It stores real Java objects instead of rows: a `Loan` holds references to
the `Book` and the `Member` it joins, so reading a loan gives you the book and the member
without a join, and a `Book` keeps the list of its own loans.

The project covers everything the course asks for: 3 entity types, full CRUD through an
`EntityManager` with begin/commit and rollback, JPQL queries of every kind in the slides, and
a working Swing GUI as the bonus.

## Participants

- Abdelrhman Gamal Elsayed (G\_\_) <!-- replace G__ with your group code, e.g. (G2) -->

> The group code is left blank on purpose. Fill in the `G__` next to the name before you submit.

## Screenshots

![Books tab](docs/gui-books.png)

| Members | Loans | Reports |
| --- | --- | --- |
| ![Members tab](docs/gui-members.png) | ![Loans tab](docs/gui-loans.png) | ![Reports tab](docs/gui-reports.png) |

## Domain model

Three entities, with both relations mapped in both directions:

```
Book 1 ------------ * Loan * ------------ 1 Member
```

A book's category is a plain text field on `Book` (`"Computer Science"`), not a fourth entity.

| Entity | What it holds |
| --- | --- |
| `Book` | ISBN, title, author, year, price, category name, copy counters, plus `@OneToMany List<Loan> loans` |
| `Member` | Name, email, phone, join date, active flag, plus `@OneToMany List<Loan> loans` |
| `Loan` | References to the borrowed `Book` and the borrowing `Member`, borrow/due/return dates, late fee |

Every relation is mapped in both directions. The `@ManyToOne` side owns the reference, so a loan
is created by handing it a `Book` and a `Member`; the `@OneToMany` side is the read-only view of
the same relation and is what lets `book.getLoans()` or `member.getLoans()` walk back. Neither
collection cascades, so deleting a book or a member never deletes history behind your back.

## Where each requirement is implemented

| Requirement from the slides | Where it lives |
| --- | --- |
| At least 3 entity types | 3 entities in `src/main/java/edu/is421/library/model/` (`Book`, `Member`, `Loan`) |
| `@Entity`, `@Id`, `@GeneratedValue` | every entity in `model/` |
| Relations (`@ManyToOne`) | `Loan.book` and `Loan.member`, the owning sides of both relations |
| Relations (`@OneToMany`) | `Book.loans` (`mappedBy = "book"`) and `Member.loans` (`mappedBy = "member"`), the inverse sides, lazily loaded, no cascade |
| Empty and parameterised constructors | every entity |
| Getters and setters | every entity |
| EntityManagerFactory + EntityManager | `dao/Jpa.java` |
| Transaction: begin, work, commit, rollback | `dao/Jpa.java`, method `inTransaction()` (the single place the pattern is written) |
| Create (persist) | `dao/BookDao.java` `create()`, same in `MemberDao`, `CategoryDao`, `LoanDao` |
| Read (find / queries) | `dao/*Dao.java` `findById()`, `findAll()`, ... |
| Update (managed entity + merge) | `service/LibraryService.java` `updateBook()`, `updateMember()`; `dao/*Dao.java` `update()` |
| Delete (remove) | `dao/*Dao.java` `delete()`, `service/LibraryService.java` `deleteBook()`, `deleteMember()` |
| Rollback demonstrated | `service/LibraryService.java` `borrowBook()` (a rejected borrow leaves nothing behind); checked by `Demo.java` |
| Untyped `Query` | `report/Reports.java` `booksCheaperThan()` |
| `TypedQuery` | `report/Reports.java` `searchByTitle()`, `booksByAuthorStartingWith()` |
| `@NamedQuery` on entities | `model/Book.java`, `model/Member.java`, `model/Loan.java`; used in `Reports.availableBooks()`, `Reports.overdueLoans()`, `MemberDao.findByEmail()` |
| Named parameters (`:name`) | e.g. `Book.findByTitle`, `Loan.findOverdue`, `Member.findByEmail` |
| Ordinal parameters (`?1`) | `Reports.booksByAuthorStartingWith()` |
| Aggregate COUNT | `Reports.countBooks()`, `countMembers()`, `countActiveLoans()` |
| Aggregate SUM | `Reports.totalCopies()`, `totalFines()` |
| Aggregate AVG | `Reports.averagePrice()` |
| Aggregate MIN and MAX | `Reports.publishedYearRange()` |
| GROUP BY | `Reports.booksPerCategory()`, `loansPerMember()`, `mostBorrowedBooks()` |
| GUI (bonus) | `ui/LibraryFrame.java`, four tabs: Books, Members, Loans, Reports |

## Project structure

```
.
├── build.sh                 compiles the project into build/classes
├── run.sh                   runs the GUI, or the console demo
├── get-deps.sh              downloads the three jars into lib/
├── pom.xml                  optional Maven build
├── db/library.odb           the ObjectDB database file (sample data included)
├── docs/                    screenshots used in this README
├── lib/                     third-party jars (downloaded, not committed)
└── src/main/
    ├── java/edu/is421/library/
    │   ├── Main.java              entry point: GUI or demo
    │   ├── Demo.java              console walkthrough with checks
    │   ├── model/                 the 3 entities
    │   ├── dao/                   Jpa helper + one DAO per entity
    │   ├── service/               business rules (borrow, return, delete guards)
    │   ├── report/                all JPQL queries and the printable reports
    │   └── ui/                    the Swing GUI
    └── resources/META-INF/persistence.xml
```

## Requirements

- **JDK 11 or newer** (built and tested with JDK 21, compiled with `--release 11`)
- Internet access once, to download the jars (or copy them from the ObjectDB SDK zip)

The three jars are:

| Jar | Why |
| --- | --- |
| `objectdb.jar` | ObjectDB runtime and its JPA provider |
| `javax.persistence-api-2.2.jar` | the `javax.persistence` annotations and interfaces |
| `javax.transaction-api-1.3.jar` | the JTA interfaces the provider refers to |

## How to run

```bash
./get-deps.sh      # downloads the three jars into lib/  (skip if lib/ already has them)
./build.sh         # compiles into build/classes
./run.sh           # opens the GUI
./run.sh demo      # console walkthrough: CRUD, rollback, borrow, return, every query
```

On Windows use Git Bash for the scripts, or follow the Eclipse steps below.

### Eclipse

1. `File -> New -> Java Project`, uncheck "use default location" and point it at this folder.
2. Right-click the project -> `Build Path` -> `Configure Build Path` -> `Libraries` -> `Add External JARs`
   and add the three jars from `lib/`.
3. Run `edu.is421.library.Main`. The `persistence.xml` is already under `src/main/resources`, so
   mark that folder as a source folder (right-click -> `Build Path` -> `Use as Source Folder`).

### Maven (optional)

`pom.xml` pulls ObjectDB from the ObjectDB repository, so `mvn compile` works without `lib/`.
`./build.sh` is the path this project was tested with.

## The database file

- The database is one file: `db/library.odb`. It is committed with sample data: 10 books in
  4 category names, 4 members, and 3 loans (one overdue, one returned late with a fine).
- Delete the file and run again to start from an empty database; the app re-seeds it on startup.
- Point the app somewhere else with `java -Dlibrary.db=/path/to/other.odb ...`.
- ObjectDB assigns object ids from one counter shared by all entity types, so in a fresh
  database the books are 1 to 10, the members 11 to 14 and the loans 15 to 17. They are unique
  and generated by `@GeneratedValue`.
- To look inside the file, open it with the ObjectDB Explorer that comes with the ObjectDB SDK
  (`bin/explorer.sh` on Linux/macOS, `bin/explorer.exe` on Windows).

## How the code is layered

```
ui/LibraryFrame  ->  service/LibraryService  ->  dao/*Dao  ->  dao/Jpa  ->  ObjectDB
```

- The GUI only calls the service.
- The service holds the rules: an inactive member cannot borrow, a book with no copies left
  cannot be borrowed, a book or member with copies still out cannot be deleted, a late return
  costs 5 EGP per day.
- The DAOs hold the plain CRUD calls.
- `Jpa` holds the factory and the one begin/commit/rollback helper every write goes through.

## Submitting

The course asks for the code **and** the `.odb` file in the repository:

```bash
git init
git add .
git commit -m "IS421 ObjectDB library project"
git branch -M main
git remote add origin https://github.com/<your-username>/<repo-name>.git
git push -u origin main
```

Create the empty repository on GitHub first, without a README, so the push has somewhere to go.
`lib/*.jar` and `build/` are in `.gitignore`; `db/library.odb` is deliberately **not** ignored.
