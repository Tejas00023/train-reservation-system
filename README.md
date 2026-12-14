# Train Reservation System (Java 21 Swing + JDBC + MySQL 8.4)

A desktop Train Reservation System built using **Java 21 (Swing)**, **JDBC**, and **MySQL 8.4** without Maven, organized in clean OOP packages and compiled directly with `javac`.

---

## Features

- **User Registration & Login**: Accounts are stored in MySQL with salted `PBKDF2WithHmacSHA256` password hashes (`PasswordHasher`).
- **Startup Database Check**: Verifies `config/db.properties` and MySQL connectivity on launch, showing a clear Retry/Exit error dialog if MySQL is unreachable.
- **Modern Dashboard**: Sidebar navigation, live summary cards (Total Bookings, Confirmed, Cancelled, Available Trains), quick actions, and an available trains directory table.
- **Ticket Booking with Auto Train Name**: Typing a train number automatically fetches and fills the train name, source/destination stations, schedule, and estimated fare (a quick-select dropdown is also provided).
- **Unique PNR Generation**: Generates a unique 11-character PNR (e.g., `PNR84920173`) for every booking and displays it immediately after booking.
- **Conflict-Free Seat Allocation**: Runs inside a single database transaction with row locking (`FOR UPDATE`), checks the train's `total_seats` limit, and enforces uniqueness at both the Java and MySQL levels so two confirmed tickets never get the same seat.
- **Past-Date Protection & Input Validation**: Rejects past journey dates and validates names, usernames, emails, phone numbers, password strength, ages (`1–120`), stations, and PNR format.
- **Cancel Ticket by PNR**: Users can search by PNR, review the ticket details card, and confirm before cancelling. Cancelled seats become free for future bookings.
- **Per-User Access Control & Booking History**: Users can view and cancel **only their own tickets**. Booking History includes live search, status filtering (`All`, `CONFIRMED`, `CANCELLED`), and full ticket detail popups.

---

## Setup Steps (Windows PowerShell)

### 1. Prerequisites
- **Java 21** (`javac` and `java` available on PATH)
- **MySQL 8.4** running on `localhost:3306` with database `train_reservation` created

### 2. Add MySQL Connector/J to `lib\`
1. Download the **Platform Independent (ZIP)** version of **MySQL Connector/J** from:  
   `https://dev.mysql.com/downloads/connector/j/`
2. Extract the `.jar` file into the `lib\` folder:
   ```powershell
   cd C:\Users\Tejas\OnlineReservationSystem
   Expand-Archive -Path "$env:USERPROFILE\Downloads\mysql-connector-j-*.zip" -DestinationPath "$env:TEMP\mysql_conn" -Force
   Copy-Item "$env:TEMP\mysql_conn\mysql-connector-j-*\mysql-connector-j-*.jar" -Destination ".\lib\"
   Remove-Item "$env:TEMP\mysql_conn" -Recurse -Force
   ```

### 3. Create Tables and Sample Trains (`schema.sql`)
Run `sql\schema.sql` in PowerShell using `Get-Content` (PowerShell does not support `<` redirection):
```powershell
cd C:\Users\Tejas\OnlineReservationSystem
Get-Content .\sql\schema.sql -Raw | mysql -u root -p train_reservation
```

### 4. Configure Database Credentials
Open `config\db.properties` and enter your MySQL password after `db.password=`:
```properties
db.url=jdbc:mysql://localhost:3306/train_reservation?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8
db.user=root
db.password=YOUR_MYSQL_PASSWORD_HERE
```

---

## How to Compile and Run

From the project root (`C:\Users\Tejas\OnlineReservationSystem`):

1. **Compile** all Java files into `out\`:
   ```powershell
   .\compile.bat
   ```
2. **Run** the application:
   ```powershell
   .\run.bat
   ```

---

## Database Tables (`train_reservation`)

### 1. `users`
Stores registered user accounts.
- `user_id` (`INT`, `AUTO_INCREMENT PRIMARY KEY`)
- `full_name` (`VARCHAR(100)`, `NOT NULL`)
- `username` (`VARCHAR(50)`, `NOT NULL UNIQUE`)
- `email` (`VARCHAR(120)`, `NOT NULL UNIQUE`)
- `phone` (`VARCHAR(15)`, `NOT NULL`)
- `password_hash` (`VARCHAR(255)`, `NOT NULL` — stored as `Base64(salt):Base64(hash)`)
- `created_at` (`TIMESTAMP`, `DEFAULT CURRENT_TIMESTAMP`)

### 2. `trains`
Master list of trains used for auto-filling train names, routes, and fares.
- `train_number` (`VARCHAR(10)`, `PRIMARY KEY`)
- `train_name` (`VARCHAR(120)`, `NOT NULL`)
- `source_station` (`VARCHAR(80)`, `NOT NULL`)
- `destination_station` (`VARCHAR(80)`, `NOT NULL`)
- `departure_time` (`TIME`, `NOT NULL`)
- `arrival_time` (`TIME`, `NOT NULL`)
- `base_fare` (`DECIMAL(10,2)`, `NOT NULL`)
- `total_seats` (`INT`, `NOT NULL DEFAULT 100`)

### 3. `reservations`
Stores both `CONFIRMED` and `CANCELLED` tickets so booking history keeps a full record.
- `reservation_id` (`INT`, `AUTO_INCREMENT PRIMARY KEY`)
- `pnr_number` (`VARCHAR(12)`, `NOT NULL UNIQUE`)
- `user_id` (`INT`, `NOT NULL`, foreign key to `users.user_id`)
- `train_number` (`VARCHAR(10)`, `NOT NULL`, foreign key to `trains.train_number`)
- `passenger_name`, `passenger_age` (`CHECK 1..120`), `passenger_gender` (`Male`/`Female`/`Other`), `passenger_phone`
- `class_type` (`ENUM('SL','3A','2A','1A','CC')`)
- `journey_date` (`DATE`, `NOT NULL`)
- `from_station`, `to_station` (`VARCHAR(80)`, `NOT NULL`)
- `seat_number` (`VARCHAR(15)`, `NOT NULL`, e.g., `S1-01`)
- `fare` (`DECIMAL(10,2)`, `NOT NULL`, `CHECK (fare > 0)`)
- `status` (`ENUM('CONFIRMED','CANCELLED')`, `DEFAULT 'CONFIRMED'`)
- `booked_at` (`TIMESTAMP`), `cancelled_at` (`TIMESTAMP NULL`)
- `active_seat_flag` (`TINYINT GENERATED ALWAYS AS (IF(status = 'CONFIRMED', 1, NULL)) STORED`) with `UNIQUE KEY uq_confirmed_seat (train_number, journey_date, class_type, seat_number, active_seat_flag)` — guarantees two confirmed tickets can never hold the same seat, while cancelled seats can be booked again.

---

## Purpose of Every File

### Root, Config, SQL & Build Files
| File | Purpose |
|---|---|
| `compile.bat` | Collects all `.java` files under `src\` and compiles them with `javac --release 21` into `out\`. |
| `run.bat` | Launches `com.trainreservation.Main` with `out\` and `lib\*` on the classpath. |
| `config\db.properties` | Stores the JDBC URL, MySQL username, and password (filled in by the user). |
| `lib\README.txt` | Marks the `lib\` folder where `mysql-connector-j-*.jar` is placed. |
| `sql\schema.sql` | Creates the `users`, `trains`, and `reservations` tables and inserts 10 sample trains. |
| `README.md` | Project documentation, setup guide, file reference, and viva Q&A. |

### Entry Point & Config (`com.trainreservation` / `config`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\Main.java` | Starts the app, applies the Swing look-and-feel, checks MySQL connectivity (with Retry/Exit), and opens `LoginFrame`. |
| `src\com\trainreservation\config\DatabaseConfig.java` | Reads and validates `config\db.properties` without exposing the password. |
| `src\com\trainreservation\config\DatabaseConnection.java` | Opens JDBC `Connection` objects via `DriverManager`, supports config reload, and tests connectivity. |

### Models (`com.trainreservation.model`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\model\ClassType.java` | Enum for travel classes (`SL`, `3A`, `2A`, `1A`, `CC`), fare multipliers, and coach prefixes (`S`, `B`, `A`, `H`, `C`). |
| `src\com\trainreservation\model\ReservationStatus.java` | Enum for ticket states (`CONFIRMED`, `CANCELLED`). |
| `src\com\trainreservation\model\User.java` | Entity representing a registered user in the `users` table. |
| `src\com\trainreservation\model\Train.java` | Entity representing a train in `trains`, including fare calculation per class. |
| `src\com\trainreservation\model\Reservation.java` | Entity representing a booked or cancelled ticket in `reservations`. |

### Utilities (`com.trainreservation.util`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\util\PasswordHasher.java` | Hashes and verifies passwords using `PBKDF2WithHmacSHA256` with a random 16-byte salt per user. |
| `src\com\trainreservation\util\PNRGenerator.java` | Generates random 11-character PNR codes (`PNR` + 8 digits) using `SecureRandom`. |
| `src\com\trainreservation\util\ValidationUtil.java` | Validates names, usernames, emails, phone numbers, passwords, ages, dates (no past dates), stations, train numbers, and PNRs. |

### Data Access Objects (`com.trainreservation.dao`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\dao\UserDAO.java` | Runs JDBC queries to insert users, check username/email uniqueness, and fetch users for login. |
| `src\com\trainreservation\dao\TrainDAO.java` | Fetches trains by train number (including row-locking `FOR UPDATE` during booking) and lists all trains. |
| `src\com\trainreservation\dao\ReservationDAO.java` | Runs JDBC queries for seat counting/locking, inserting tickets, and per-user PNR lookup, cancellation, and history. |

### Services (`com.trainreservation.service`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\service\AuthService.java` | Handles registration and login business logic (validation, duplicate checks, password hashing/verification). |
| `src\com\trainreservation\service\TrainService.java` | Handles train lookup (including quiet live lookup while typing) and schedule listing. |
| `src\com\trainreservation\service\ReservationService.java` | Coordinates transactional ticket booking, total-seat checks, seat allocation, unique PNR generation, cancellation, and user history. |

### User Interface (`com.trainreservation.ui`)
| File | Purpose |
|---|---|
| `src\com\trainreservation\ui\UITheme.java` | Shared color palette, fonts, styled text inputs, cards, buttons with hover states, and popup dialogs. |
| `src\com\trainreservation\ui\LoginFrame.java` | Split-panel login window that authenticates users and opens `DashboardFrame`. |
| `src\com\trainreservation\ui\RegisterFrame.java` | Account registration window with validation and background submission. |
| `src\com\trainreservation\ui\DashboardFrame.java` | Main dashboard with sidebar navigation, live booking/train stats, trains directory, and `CardLayout` views. |
| `src\com\trainreservation\ui\BookTicketPanel.java` | Ticket booking screen with live auto train-name lookup, fare preview, date check, and PNR confirmation dialog. |
| `src\com\trainreservation\ui\CancelTicketPanel.java` | PNR lookup screen that displays ticket details and asks for confirmation before cancelling a user's own ticket. |
| `src\com\trainreservation\ui\BookingHistoryPanel.java` | Searchable and filterable table of the logged-in user's bookings with a detailed ticket viewer. |

---

## 10 Viva Questions with Answers

1. **Why is the project divided into `model`, `dao`, `service`, `util`, `config`, and `ui` packages?**  
   This follows layered OOP architecture (separation of concerns). UI screens handle only display and user events, `service` enforces business rules and transactions, `dao` contains all SQL queries, `model` holds data objects, and `util`/`config` keep reusable helpers and connection setup isolated.

2. **How are passwords secured instead of storing plain text?**  
   `PasswordHasher` uses `PBKDF2WithHmacSHA256` (65,536 iterations) with a unique random 16-byte `SecureRandom` salt for every user, stored as `Base64(salt):Base64(hash)`. During login, `MessageDigest.isEqual` performs a constant-time comparison.

3. **How do you prevent SQL Injection in JDBC?**  
   Every query in `UserDAO`, `TrainDAO`, and `ReservationDAO` uses `PreparedStatement` with `?` placeholders instead of string concatenation, so user input is always treated strictly as data, never as SQL code.

4. **How do you guarantee two confirmed tickets never receive the same seat?**  
   First, `ReservationService.bookTicket` runs inside a single JDBC transaction (`setAutoCommit(false)`), locks the train row and existing confirmed seats (`SELECT ... FOR UPDATE`), checks `total_seats`, and picks the next free seat. Second, MySQL enforces a `UNIQUE` index (`uq_confirmed_seat`) using a generated column `active_seat_flag` (`1` for `CONFIRMED`, `NULL` for `CANCELLED`).

5. **Why does cancelling a ticket update `status` to `CANCELLED` instead of deleting the row?**  
   Keeping the row preserves a complete audit trail in **Booking History** with `cancelled_at` timestamps, while `active_seat_flag` becomes `NULL` so the cancelled seat can still be re-booked by another passenger.

6. **How does the system ensure a user can view or cancel only their own tickets?**  
   Every PNR lookup, cancellation, and history query in `ReservationDAO` includes `WHERE ... AND user_id = ?` using the authenticated `User`'s `userId`. Even if a user types another person's PNR, the query returns nothing.

7. **How is a unique PNR generated?**  
   `PNRGenerator` builds an 11-character code (`PNR` + 8 random digits from `SecureRandom`). Inside the booking transaction, `ReservationService` checks `existsByPnr` before inserting, and the `pnr_number` column also has a `UNIQUE` constraint in MySQL.

8. **Why does the UI use `SwingWorker` for database operations?**  
   Swing runs UI painting and events on the Event Dispatch Thread (EDT). Running JDBC queries inside `SwingWorker.doInBackground()` keeps the window responsive and prevents the UI from freezing while waiting on MySQL.

9. **How does "auto train name from train number" work smoothly as the user types?**  
   `BookTicketPanel` attaches a `DocumentListener` to the train number field with a 250 ms `Swing Timer` debounce. When typing pauses, a `SwingWorker` queries `TrainService.lookupQuietly`, checks that the field text hasn't changed while querying, and auto-fills the train name, stations, and fare.

10. **Why is the database password stored in `config/db.properties` instead of Java source code?**  
    Keeping credentials in an external properties file avoids hardcoding sensitive secrets into source code and lets the user update the password or database URL without recompiling the project.
