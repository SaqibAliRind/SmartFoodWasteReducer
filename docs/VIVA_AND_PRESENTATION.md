# Smart Food Waste Reducer — Presentation & Viva Guide

## 1. Project Overview
Smart Food Waste Reducer is a Java 21 + JavaFX desktop application connected to MongoDB Atlas that tracks food inventory, detects expiring and low-stock items, suggests recipes, coordinates donations, visualizes analytics, and exports PDF reports.

## 2. Java OOP Concepts Used
- **Encapsulation**: `FoodItem`, `Donation`, and `User` models keep fields `private` with public getters/setters.
- **Abstraction**: `FoodManager`, `DonationManager`, `UserManager`, and `MongoDBConnection` hide MongoDB driver queries behind clean Java methods.
- **Inheritance**: `Main` extends `javafx.application.Application` and overrides `start(Stage)`.
- **Polymorphism**: Custom JavaFX `TableCell` implementations override `updateItem(...)` to render dynamic status pills.

## 3. JavaFX Architecture
- **FXML**: Declarative XML UI layouts in `src/main/resources/fxml/`.
- **Controllers**: `com.smartfoodwaste.ui.controller.*` handle user events and bind data to UI controls.
- **CSS**: `src/main/resources/css/styles.css` provides a unified green-and-white theme across all screens.
- **Navigation**: `SceneManager` switches primary scenes (`login`, `register`, `dashboard`) and loads sub-views into the Dashboard `StackPane`.

## 4. Authentication & Authorization
- **Password Hashing**: `UserManager` uses `PBKDF2WithHmacSHA256` with 120,000 iterations and a 16-byte `SecureRandom` salt, compared in constant time via `MessageDigest.isEqual`.
- **RBAC**: `UserSession` tracks the logged-in user and role (`Admin` vs `User`). Restricted operations are enforced both in the UI (disabled buttons/nav) and in managers (`FoodManager.requireAdmin()`, `DonationManager.requireAdmin()`, `PDFReportGenerator`).

## 5. Common Viva Questions & Answers

**Q1: Why did you migrate from Java Swing to JavaFX?**
A: JavaFX separates UI layout (FXML), styling (CSS), and logic (Controllers), offers modern controls (`TableView`, `DatePicker`, native `PieChart`/`BarChart`), and supports hardware-accelerated rendering.

**Q2: How are passwords stored securely in MongoDB?**
A: Passwords are never stored in plaintext. `UserManager` generates a random 16-byte salt per user and derives a 256-bit hash using `PBKDF2WithHmacSHA256` (120,000 iterations).

**Q3: How is Role-Based Access Control enforced?**
A: Both at the UI layer (disabling Admin-only actions for normal users) and at the business-logic layer (`requireAdmin()` in `FoodManager`, `DonationManager`, and `PDFReportGenerator` throwing `SecurityException`).

**Q4: How are MongoDB credentials protected?**
A: Credentials are loaded from `.env` at runtime by `MongoDBConnection` and excluded from Git via `.gitignore` (`.env.example` documents the required keys without secrets).

**Q5: How does the application generate PDF reports?**
A: `PDFReportGenerator` uses iText 5 (`PdfPTable`, `PdfPageEventHelper`) to summarize total, available, used, wasted, expired, and expiring-soon items alongside the full inventory table and page-numbered footer.
