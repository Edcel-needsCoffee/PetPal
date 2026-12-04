# PetPal

PetPal is a Windows desktop app for managing pet vaccinations. It needs Java 17 or newer and a running MySQL 8 server.

## 1. Unzip PetPal

Extract the project ZIP to a folder on your computer. Keep the `database` folder, `run.bat`, and `config.properties` together. If you only received the packaged app, keep its JAR beside `run.bat` and `config.properties`.

Install a Java 17+ JDK. You do not need Maven to run the packaged app.

## 2. Set up MySQL

1. Install and start **MySQL Server 8**. MySQL Workbench is the program you use to manage the server; installing Workbench alone does not install or start MySQL Server.
2. Open Workbench and connect to your local MySQL server.
3. Select **File → Open SQL Script**, then open `database/schema.sql` from the unzipped folder.
4. Click the lightning bolt to run the script. In the Schemas panel, refresh and check that `pet_vaccination_db` appears.

The script creates the PetPal database, tables, and starter data.

## 3. Configure PetPal

Open `config.properties` in a text editor. Enter the MySQL username and password you use to connect to your local server:

```properties
db.url=jdbc:mysql://localhost:3306/pet_vaccination_db?sslMode=REQUIRED&serverTimezone=Asia/Manila&connectTimeout=5000&socketTimeout=5000
db.username=YOUR_MYSQL_USERNAME
db.password=YOUR_MYSQL_PASSWORD
```

Save the file. Keep it private because it contains your database password.

## 4. Run PetPal

Make sure MySQL Server is running, then double-click `run.bat`. Sign in with the starter account:

- Username: `admin`
- Password: `Admin@123`

Change the starter password after signing in if your installation provides that option.

## If something goes wrong

- **PetPal cannot connect:** Check that the MySQL Server service is running and that the username, password, and database name in `config.properties` are correct.
- **The database is missing:** Run `database/schema.sql` in Workbench, then refresh the Schemas panel.
- **Java or the app JAR is missing:** Install Java 17+ or restore the packaged JAR beside `run.bat`.
- **Need startup details:** Check `logs/app.log`.

## Build from source (optional)

Install JDK 17+ and Maven, open a terminal in the project folder, and run:

```text
mvn clean package
```

The packaged application is created at `target/petpal.jar`.
