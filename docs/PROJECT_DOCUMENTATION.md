# Smart Food Waste Reducer — Project Documentation

## 1. Project Introduction
**Smart Food Waste Reducer** is a Java 21 desktop application built with JavaFX and MongoDB Atlas to help households, cafeterias, and organizations track food inventory, monitor upcoming expiry dates, reduce preventable food waste, coordinate surplus food donations, and generate structured PDF reports.

## 2. Problem Statement
Significant quantities of edible food are wasted daily due to poor inventory visibility, forgotten expiry dates, lack of timely consumption reminders, and uncoordinated surplus redistribution. Manual tracking is error-prone and provides no real-time analytics.

## 3. Objectives
- Provide a clean, responsive JavaFX desktop interface for managing food inventory.
- Store and retrieve persistent records in MongoDB Atlas (`FoodItems`, `Donations`, `Users`).
- Detect expired, expiring-today, expiring-within-7-days, and low-stock items automatically.
- Offer smart usage recommendations and ingredient-based recipe suggestions.
- Visualize utilization and category metrics using native JavaFX Charts.
- Enforce Role-Based Access Control (RBAC) separating `Admin` and `User` capabilities.
- Export formatted inventory and waste summary reports to PDF.

## 4. Scope
- Desktop application running on Java 21 (Windows/macOS/Linux).
- Single-tenant MongoDB Atlas backend configured via `.env`.
- Note for production: Desktop-side role checks (`UserSession`) should be paired with a trusted backend API/authorization layer for tamper-proof multi-user security.

## 5. Requirements

### Functional Requirements
1. User registration (`User` role) and authentication (`PBKDF2WithHmacSHA256`).
2. Role-based access control (`Admin` vs. `User`).
3. Food CRUD (Add/Update/Delete for Admin; View/Search/Sort for all users).
4. Expiry tracking (expired, today, ≤7 days) and low-stock alerts (≤5 units).
5. Smart suggestions and recipe suggestions from available items.
6. Interactive JavaFX Analytics charts and utilization progress.
7. Food donation submission (all users) and donation history (Admin).
8. PDF report generation (Admin).

### Non-Functional Requirements
- **Security**: Salted PBKDF2 password hashing; credentials isolated in `.env`.
- **Usability**: Consistent green-and-white JavaFX CSS theme, inline validation, confirmation dialogs.
- **Maintainability**: Layered architecture (Models, Database, Managers, Services, Reports, FXML/Controllers).

### Software & Hardware Requirements
- **Software**: JDK 21, Apache Maven 3.8+, JavaFX 21, MongoDB Atlas account.
- **Hardware**: Dual-core CPU, 4 GB RAM (8 GB recommended), 500 MB free disk space, internet connection for MongoDB Atlas.

## 6. System Architecture

```mermaid
flowchart LR
    UI["JavaFX Views (FXML + CSS)"] --> CTRL["UI Controllers"]
    CTRL --> SESSION["UserSession (RBAC)"]
    CTRL --> MGR["Managers (Food, Donation, User)"]
    CTRL --> SVC["Services (RecipeSuggestionEngine)"]
    CTRL --> RPT["PDFReportGenerator (iText 5)"]
    MGR --> DB["MongoDBConnection"]
    RPT --> MGR
    DB --> ATLAS[("MongoDB Atlas")]
```

## 7. UML Diagrams

### Use Case Diagram
```mermaid
flowchart LR
    User(["Normal User"])
    Admin(["Admin User"])
    User --> UC1["Login / Register"]
    User --> UC2["View & Search Food"]
    User --> UC3["Track Expiry & Suggestions"]
    User --> UC4["View Analytics & Recipes"]
    User --> UC5["Submit Food Donation"]
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6["Add / Update / Delete Food"]
    Admin --> UC7["Generate PDF Report"]
    Admin --> UC8["View Donation History"]
```

### Class Diagram (Core Domain & Managers)
```mermaid
classDiagram
    class User {
        -String username
        -String email
        -String password
        -String role
    }
    class FoodItem {
        -String id
        -String name
        -String category
        -int quantity
        -String expiryDate
        -String status
    }
    class Donation {
        -String donationId
        -String foodName
        -String donorName
        -String donorContact
        -int quantity
        -String donationDate
        -String status
    }
    class UserManager {
        +registerUser(User)
        +loginUser(String, String) User
    }
    class FoodManager {
        +addFood(FoodItem)
        +getAllFood() List~FoodItem~
        +updateFood(String, int)
        +deleteFood(String)
    }
    class DonationManager {
        +addDonation(Donation)
        +getAllDonations() List~Donation~
    }
    UserManager --> User
    FoodManager --> FoodItem
    DonationManager --> Donation
```

### Activity Diagram (Add Food Workflow)
```mermaid
flowchart TD
    A["Open Add Food"] --> B["Enter ID, Name, Category, Qty, Expiry, Status"]
    B --> C{"Valid Inputs?"}
    C -- No --> D["Show Validation Error"] --> B
    C -- Yes --> E{"Is Admin & Unique ID?"}
    E -- No --> F["Throw Security/IllegalArgument Error"]
    E -- Yes --> G["Insert into MongoDB FoodItems"]
    G --> H["Show Success Alert & Clear Form"]
```

### Sequence Diagram (Login Flow)
```mermaid
sequenceDiagram
    actor U as User
    participant LC as LoginController
    participant UM as UserManager
    participant DB as MongoDB Atlas
    participant US as UserSession
    U->>LC: Enter credentials & click Sign In
    LC->>UM: loginUser(usernameOrEmail, password)
    UM->>DB: Find user in Users collection
    DB-->>UM: User document (hash + salt + role)
    UM->>UM: Verify PBKDF2WithHmacSHA256 hash
    UM-->>LC: User object (or null)
    LC->>US: setCurrentUser(user)
    LC->>U: Open JavaFX Dashboard
```

## 8. Database Design (MongoDB Atlas)
- **`Users`**: `username`, `email`, `passwordHash`, `passwordSalt`, `role` (`"Admin"` or `"User"`)
- **`FoodItems`**: `id`, `name`, `category`, `quantity`, `expiryDate` (`YYYY-MM-DD`), `status` (`Available` | `Used` | `Wasted`)
- **`Donations`**: `donationId`, `foodName`, `donorName`, `donorContact`, `quantity`, `donationDate`, `status` (`Pending` | `Donated` | `Completed`)

## 9. Testing Summary
- **Compilation**: Verified `mvn clean compile` passes with 27 Java source files and 13 resource files (FXML + CSS) on Java 21.
- **Runtime Launch**: Verified `mvn javafx:run` starts the JavaFX `Application` cleanly.
- **RBAC & Validation**: Verified Admin-only guards in `FoodManager`, `DonationManager`, `PDFReportGenerator`, and UI controllers.

## 10. Conclusion & Future Enhancements
The migration from Java Swing to JavaFX delivers a modern, maintainable, and responsive desktop experience while preserving all MongoDB data, business logic, and security controls. Future enhancements include a REST backend for centralized authorization, automated email/push expiry notifications, and barcode scanning.
