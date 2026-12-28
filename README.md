# Smart Food Waste Reducer

A modern Java 21 + JavaFX desktop application backed by MongoDB Atlas for tracking food inventory, monitoring expiry dates, reducing food waste, coordinating surplus food donations, analyzing utilization metrics, and generating PDF reports.

## Key Features

- **Authentication & Role-Based Access Control (RBAC)**
  - Secure login & registration using `PBKDF2WithHmacSHA256` (120,000 iterations + 16-byte random salt).
  - Public registration assigns the standard `User` role; Admin privileges are protected at both UI and manager layers.
- **Dashboard & Live Metrics**
  - Real-time MongoDB KPI cards: Total Records, Available, Used, Wasted, Total Quantity, Expired, Expiring Soon (≤ 7 days), and Low Stock (≤ 5).
  - Food Waste Impact progress bar, live clock, and clickable alert details.
- **Food Inventory Management**
  - Add Food (Admin), View & Search Food (live filter + status filter), Sortable `TableView`, Update Quantity (Admin), and Delete Food with confirmation (Admin).
- **Expiry Tracking & Smart Suggestions**
  - Automated detection of expired, expiring today, expiring within 7 days, and low-stock items with color-coded status pills.
  - Actionable meal and usage suggestions based on expiry and item type.
- **Food Analytics (JavaFX Charts)**
  - Food Distribution `PieChart`, Used vs. Wasted `BarChart`, Category Analysis `BarChart`, and Utilization `ProgressBar`.
- **PDF Reports (Admin)**
  - Generates `FoodWasteReport.pdf` via iText 5 with summary statistics, expiry breakdown, inventory table, and page-numbered footer.
- **Food Donations & Recipe Suggestions**
  - Record donations (`Donations` collection), view Admin-only Donation History, and browse recipe ideas matched to available ingredients.

## Technology Stack

- **Java 21** & **Maven**
- **JavaFX 21** (`javafx-controls`, `javafx-fxml`, `javafx-graphics`, `javafx-maven-plugin`)
- **MongoDB Atlas** (`mongodb-driver-sync` 5.5.1)
- **iText 5** (`itextpdf` 5.5.13.4)

## Setup & Installation

1. **Clone the repository** and open the project folder.
2. **Configure MongoDB Atlas**:
   Copy `.env.example` to `.env` and fill in your connection details:
   ```properties
   MONGODB_URI=mongodb+srv://<username>:<password>@<cluster>.mongodb.net/
   MONGODB_DATABASE=SmartFoodWasteDB
   ```
   *(Never commit `.env` to Git.)*

## Build & Run Commands

Compile the project:
```bash
mvn clean compile
```

Run the JavaFX application:
```bash
mvn javafx:run
```
*(If `JAVA_HOME` is not set globally on Windows PowerShell, set `$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"` before running Maven.)*

## Project Structure

- `src/main/java/com/smartfoodwaste/main/` — `Main.java`, `UserSession.java`
- `src/main/java/com/smartfoodwaste/model/` — `FoodItem.java`, `Donation.java`, `User.java`
- `src/main/java/com/smartfoodwaste/database/` — `MongoDBConnection.java`
- `src/main/java/com/smartfoodwaste/manager/` — `FoodManager.java`, `DonationManager.java`, `UserManager.java`
- `src/main/java/com/smartfoodwaste/service/` — `ExpiryChecker.java`, `SuggestionEngine.java`, `RecipeSuggestionEngine.java`
- `src/main/java/com/smartfoodwaste/report/` — `PDFReportGenerator.java`
- `src/main/java/com/smartfoodwaste/ui/controller/` — JavaFX FXML controllers
- `src/main/java/com/smartfoodwaste/ui/util/` — `SceneManager.java`, `AlertHelper.java`
- `src/main/resources/fxml/` — FXML views
- `src/main/resources/css/styles.css` — Green & white JavaFX design system
