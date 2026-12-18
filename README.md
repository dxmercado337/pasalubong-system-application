# pasalubong-system-application
The project: PAsalubong System Application is a group project in accordance to one of our requirements in CS 212 at Saint Louis University.

## Project Remake

A simple rebuild that only uses what the CS 212 modules cover:

- **Database** (`BigHeroSixFin.sql`): 8 InnoDB tables with PK, FK, UNIQUE and CHECK constraints,
  sample data, 3 views, 2 stored functions and 4 stored procedures.
- **Java** (`src/bigherosix/pasalubong`), following the Module 7 architecture:
  - `config/DBConnection` - one shared JDBC connection for the whole program
  - `model/` - data transfer objects with getters and setters
  - `dao/` - SQL with `PreparedStatement` and `CallableStatement`, using try-with-resources
  - `ui/` - simple Swing screens
  - `util/Validator` - form checks

## How to run

1. Import `BigHeroSixFin.sql` in MySQL (this drops and recreates the `pasalubong` database).
2. Add `lib/mysql-connector-j-9.1.0.jar` to the classpath.
3. Run `bigherosix.pasalubong.ui.MainApp`.

The connection settings (port 3306, user `root`, no password) are in `config/DBConnection.java`.

Demo password for every sample account: the first word of the name in lowercase + `123`
(for example `ella123` for Ella Tuazon, `bryan123` for Bryan Flores).
