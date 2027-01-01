# Project Setup & Apache NetBeans Guide

1. **Prerequisites**: JDK 21, Apache Maven 3.9+ (or NetBeans bundled Maven), MongoDB Atlas cluster.
2. **Environment Configuration**:
   - Copy `.env.example` to `.env` in the project root.
   - Set `MONGODB_URI` and `MONGODB_DATABASE=SmartFoodWasteDB`.
3. **Open in Apache NetBeans**:
   - Extract `Smart_Food_Waste_Reducer_NetBeans_Final.zip`.
   - Open Apache NetBeans -> `File` -> `Open Project` -> select the extracted folder.
   - Wait for Maven dependencies to download, then click **Run Project** (configured via `nbactions.xml` -> `javafx:run`).
4. **CLI Commands**:
   - Run all tests: `mvn clean test`
   - Package JAR: `mvn clean package`
   - Launch JavaFX GUI: `mvn javafx:run`
   - Database health check & seed: `mvn -DskipTests exec:java "-Dexec.mainClass=com.smartfoodwaste.seed.DatabaseSeeder" "-Dexec.args=all"`
