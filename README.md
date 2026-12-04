# PetPal Vaccination Management

Java 17+ Swing desktop app for pet vaccination records, using Maven, FlatLaf, and MySQL 8.

## Run the packaged app on Windows

1. Confirm Java 17 or later is on your PATH with `java -version`.
2. Import the database and set your MySQL credentials as described below.
3. Run `.\run.bat` from PowerShell or double-click **run.bat** in File Explorer.

To rebuild the package from source, install Maven, then run `mvn clean package`. This runs the JUnit tests and creates `target/petpal.jar`. To run from another folder, put that JAR, `run.bat`, and your local `config.properties` together. The JAR includes the app and its runtime dependencies. Keep your database credentials in the external configuration file.

## Import the database in MySQL Workbench

1. Start the MySQL Server service and open MySQL Workbench.
2. Connect to your local MySQL instance.
3. Choose **File → Open SQL Script** and open `database/schema.sql` from this project.
4. Click the lightning bolt **Execute** button to run the full script.
5. In the **Schemas** panel, refresh the list and confirm that `pet_vaccination_db` appears with the project tables and sample records.

The script creates the database, tables, indexes, foreign keys, and sample data. It can be run again without duplicating the supplied seed rows.

## Configure and launch

1. Install a JDK 17 or newer and Maven.
2. Edit `config.properties` with the username and password for your local MySQL account. The supplied password value is a placeholder.
3. From the project directory, run:

   ```text
   mvn compile exec:java
   ```

The app opens its themed login screen and checks MySQL in the background. If the connection fails, it shows a friendly message and records technical details in `logs/petpal.log`.

The schema includes a temporary administrator seed account: username `admin`, password `Admin@123`. The database stores a PBKDF2-HMAC-SHA256 hash, not the plain-text password.

## Phase 2 sign-in and navigation

Sign in with the seeded administrator account to open the workspace. Administrators see the Vaccine Types and Staff navigation sections; STAFF accounts do not. The navigation cards are ready for the modules added in the following phases.

## Phase 2 checklist

- Sign in with the seeded admin account and confirm the staff name and Administrator role appear.
- Confirm the Dashboard, Clients and Pets, Vaccinations, Appointments, Vaccine Types, Staff, Reports, and Settings sections are available.
- Try a wrong password and confirm an inline message appears.
- Log out and confirm the login screen returns.
- If a STAFF account is available, confirm Vaccine Types and Staff are hidden.

## Phase 3: clients and pets

Choose **Clients and Pets** in the workspace to open the searchable client list. Select a client to view that client's pets. Both lists use 50-row pages. Search matches the start of client names, contact numbers, and pet names. Use **Add**, **Edit**, and **Delete** actions to manage records; clients with linked pet records and pets with vaccination history are protected by the database foreign keys.

Client and pet forms validate required fields inline. Pet birth dates use `YYYY-MM-DD` and may be left blank. Save, search, list, and delete database calls run in background workers.

### Phase 3 checklist

- Search by client name, contact number, and pet name; confirm each finds the matching client.
- Select different clients and confirm the pet list updates for each one.
- Add and edit a client and pet; confirm validation messages appear for missing or invalid values.
- Confirm deleting a client or pet asks first, and linked records produce a clear error.
- With more than 50 clients or pets for one client, use Previous and Next to browse the pages.

## Phase 5 Vaccination cards

Sign in and open **Vaccinations → New Vaccination**. Select or add a client and pet, enter the vaccination details, confirm the next appointment, then review and choose **Save and Issue Card**. Dates use `YYYY-MM-DD`. A single dose completes the schedule immediately. For a series with a zero-day catalog interval, the suggested appointment is the following day because appointments must fall after the vaccination date.

### Manual checklist

- Issue a card for a series and confirm the schedule is ongoing, the card is marked issued, and Dose 1 includes the chosen appointment date.
- Issue a card requiring one dose and confirm the schedule is completed with no next appointment.
- Try a future vaccination date, zero doses, and an appointment on the vaccination date. Confirm the wizard explains each error.
- Close the wizard before saving and confirm no schedule was added.

## Phase 6 Return visits

Open **Vaccinations → Record Next Dose**, find the pet, and choose an ongoing schedule. Enter the date given and, if more doses are needed, confirm the next appointment. Each administered dose advances the schedule. The final dose completes it and leaves its next appointment blank. Earlier appointment dates remain part of the dose history.

### Manual checklist

- Record a dose for a schedule that needs more doses. Confirm the dose number advances and the new appointment is saved.
- Record the final dose. Confirm the completion dialog, the completed timestamp, and the absence of that schedule from the return visit list.
- Open the same schedule in two app sessions. Save in one, then confirm the second must refresh before saving.
- Confirm completed and cancelled schedules are excluded and invalid dates produce inline feedback.

## Phase 7 Print vaccination cards

Open **Vaccinations → Print Vaccination Card**, select a pet, and choose an issued card. Select **Print** to open the system print dialog. The card shows the pet, client, vaccine, required doses, dose history, and current next appointment. Longer histories continue on additional pages with the column headings repeated.

For a PDF copy on Windows, select **Microsoft Print to PDF** in the print dialog if it is installed.

### Manual checklist

- Print an ongoing card and confirm the names, vaccine, dose dates, and next appointment match the record.
- Print a completed card and confirm it has no current next appointment.
- Print a card with a long dose history and confirm the rows continue in order across pages.
- Cancel the system print dialog and confirm no job is submitted.

## Phase 8 Appointments and dashboard

For an existing database, execute `database/phase8-index.sql` in MySQL Workbench to add the dashboard index. Fresh installations get the index from `database/schema.sql`.

The Dashboard counts distinct pets vaccinated today, ongoing schedules, overdue appointments, and completed schedules. Appointments shows the current appointment from the latest dose on each ongoing schedule. **This Week** runs Monday through Sunday, **Overdue** covers dates before today, and **Upcoming** starts tomorrow. The app uses the computer's local date. Both screens refresh when opened or when you select **Refresh**.

### Manual checklist

- Confirm two doses for the same pet today count as one pet vaccinated on the Dashboard.
- Compare the Dashboard's overdue total with the rows under **Appointments → Overdue**.
- Check Today, This Week, Overdue, and Upcoming with known appointment dates.
- Record another dose and confirm that the new appointment replaces the previous one. Complete the schedule and confirm it leaves the queue.

## Phase 9 Reports, settings, and activity

- **Reports** filters vaccination history by pet name, pet ID (such as `#12`), vaccine name, and inclusive date range. Select **Apply filters** before exporting. **Export CSV** saves all matching rows from the applied filters.
- **Settings** changes the light or dark theme and the clinic name and logo shown in the workspace. Appearance preferences are saved for the current workstation user. Keep the selected PNG or JPEG at its original path and use a file no larger than 64 × 64 pixels. **Change password** checks your current password and updates your MySQL account record in PetPal's staff table.
- **Activity Log** is available to administrators. New card issuances, doses, schedule completions, and password changes are logged as they happen.

### Manual checklist

- Filter by pet ID, vaccine name, and date range. Compare the CSV against all matching pages.
- Save a different theme, clinic name, and logo. Restart PetPal and confirm the settings persist.
- Try changing the password with an incorrect current password. Then change it successfully and sign in with the replacement.
- Issue a card or record a return visit and verify its entry in the admin Activity Log. Confirm the Activity Log is hidden for STAFF accounts.

## Phase 10 Troubleshooting and smoke checklist

- **Launcher cannot find Java or the JAR**. Check `java -version` and confirm `target/petpal.jar` exists, or place `petpal.jar` beside `run.bat`.
- **Database connection fails**. Confirm the MySQL service is running, verify the host and port in `db.url`, and check `db.username` and `db.password`. The MySQL credentials connect the application to the database. The seeded PetPal sign-in is `admin` / `Admin@123`.
- **Database or tables are missing**. Run the full `database/schema.sql` script in Workbench on the same MySQL instance configured in `config.properties`. See `logs/petpal.log` for startup details.
- **Manual end-to-end check**. Start with `run.bat`, sign in, issue a multi-dose card, record the final dose, then check the report and print dialog.
