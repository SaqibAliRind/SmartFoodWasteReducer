package com.smartfoodwaste.seed;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Structured diagnostic, seeding, and verification report for terminal output.
 */
public class SeedReport {

    public enum Status {
        PASS, WARNING, FAILED, SKIPPED
    }

    private final Map<String, Status> projectConfig = new LinkedHashMap<>();
    private final Map<String, Status> dbConnection = new LinkedHashMap<>();
    private final Map<String, String> collectionHealth = new LinkedHashMap<>();
    private final Map<String, Status> dataIntegrity = new LinkedHashMap<>();
    private final Map<String, String> compatibilityChecks = new LinkedHashMap<>();
    private final List<String> diagnostics = new ArrayList<>();
    private final List<String> integrityIssues = new ArrayList<>();

    private int usersInserted, usersSkipped, usersFailed;
    private int foodsInserted, foodsSkipped, foodsFailed;
    private int donationsInserted, donationsSkipped, donationsFailed;
    private int wasteInserted, wasteSkipped, wasteFailed;
    private int shoppingInserted, shoppingSkipped, shoppingFailed;
    private int recipesInserted, recipesSkipped;
    private int settingsInserted, settingsSkipped, settingsFailed;

    private boolean dryRun;
    private boolean seedExecuted;
    private boolean verifyExecuted;
    private boolean duplicatePreventionVerified;

    public Map<String, Status> getProjectConfig() { return projectConfig; }
    public Map<String, Status> getDbConnection() { return dbConnection; }
    public Map<String, String> getCollectionHealth() { return collectionHealth; }
    public Map<String, Status> getDataIntegrity() { return dataIntegrity; }
    public Map<String, String> getCompatibilityChecks() { return compatibilityChecks; }
    public List<String> getDiagnostics() { return diagnostics; }
    public List<String> getIntegrityIssues() { return integrityIssues; }

    public void addDiagnostic(String msg) { diagnostics.add(msg); }
    public void addIntegrityIssue(String collection, String recordId, String issue) {
        integrityIssues.add("[" + collection + " | " + recordId + "] " + issue);
    }

    public boolean isDryRun() { return dryRun; }
    public void setDryRun(boolean dryRun) { this.dryRun = dryRun; }

    public boolean isSeedExecuted() { return seedExecuted; }
    public void setSeedExecuted(boolean seedExecuted) { this.seedExecuted = seedExecuted; }

    public boolean isVerifyExecuted() { return verifyExecuted; }
    public void setVerifyExecuted(boolean verifyExecuted) { this.verifyExecuted = verifyExecuted; }

    public boolean isDuplicatePreventionVerified() { return duplicatePreventionVerified; }
    public void setDuplicatePreventionVerified(boolean duplicatePreventionVerified) { this.duplicatePreventionVerified = duplicatePreventionVerified; }

    public void incUsers(int ins, int skip, int fail) { usersInserted += ins; usersSkipped += skip; usersFailed += fail; }
    public void incFoods(int ins, int skip, int fail) { foodsInserted += ins; foodsSkipped += skip; foodsFailed += fail; }
    public void incDonations(int ins, int skip, int fail) { donationsInserted += ins; donationsSkipped += skip; donationsFailed += fail; }
    public void incWaste(int ins, int skip, int fail) { wasteInserted += ins; wasteSkipped += skip; wasteFailed += fail; }
    public void incShopping(int ins, int skip, int fail) { shoppingInserted += ins; shoppingSkipped += skip; shoppingFailed += fail; }
    public void incRecipes(int ins, int skip) { recipesInserted += ins; recipesSkipped += skip; }
    public void incSettings(int ins, int skip, int fail) { settingsInserted += ins; settingsSkipped += skip; settingsFailed += fail; }

    public int getUsersInserted() { return usersInserted; }
    public int getFoodsInserted() { return foodsInserted; }
    public int getDonationsInserted() { return donationsInserted; }
    public int getWasteInserted() { return wasteInserted; }
    public int getShoppingInserted() { return shoppingInserted; }
    public int getSettingsInserted() { return settingsInserted; }

    public boolean hasConnectionFailure() {
        return projectConfig.containsValue(Status.FAILED) || dbConnection.containsValue(Status.FAILED);
    }

    public String getOverallStatus() {
        if (hasConnectionFailure()
                || dataIntegrity.containsValue(Status.FAILED)
                || usersFailed + foodsFailed + donationsFailed + wasteFailed + shoppingFailed + settingsFailed > 0) {
            return "FAILED";
        }
        if (dataIntegrity.containsValue(Status.WARNING) || !integrityIssues.isEmpty()) {
            return "WARNING";
        }
        return "SUCCESS";
    }

    public String formatTerminalReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("===============================================\n");
        sb.append(" SMART FOOD WASTE REDUCER\n");
        sb.append(" DATABASE DIAGNOSTICS & SEEDING TOOL\n");
        sb.append("===============================================\n\n");

        sb.append("[1] PROJECT CONFIGURATION\n");
        projectConfig.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));

        sb.append("\n[2] DATABASE CONNECTION\n");
        dbConnection.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));

        if (!collectionHealth.isEmpty()) {
            sb.append("\n[3] COLLECTION HEALTH\n");
            collectionHealth.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        }

        if (!dataIntegrity.isEmpty()) {
            sb.append("\n[4] DATA INTEGRITY\n");
            dataIntegrity.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        }

        if (seedExecuted) {
            sb.append("\n[5] SEEDING SUMMARY").append(dryRun ? " (DRY-RUN)\n" : "\n");
            sb.append("Users: inserted=").append(usersInserted).append(", skipped=").append(usersSkipped).append(", failed=").append(usersFailed).append("\n");
            sb.append("Food Items: inserted=").append(foodsInserted).append(", skipped=").append(foodsSkipped).append(", failed=").append(foodsFailed).append("\n");
            sb.append("Donations: inserted=").append(donationsInserted).append(", skipped=").append(donationsSkipped).append(", failed=").append(donationsFailed).append("\n");
            sb.append("Waste Records: inserted=").append(wasteInserted).append(", skipped=").append(wasteSkipped).append(", failed=").append(wasteFailed).append("\n");
            sb.append("Shopping Lists: inserted=").append(shoppingInserted).append(", skipped=").append(shoppingSkipped).append(", failed=").append(shoppingFailed).append("\n");
            sb.append("Recipes: inserted=").append(recipesInserted).append(", skipped=").append(recipesSkipped).append("\n");
            sb.append("Settings: inserted=").append(settingsInserted).append(", skipped=").append(settingsSkipped).append(", failed=").append(settingsFailed).append("\n");
        }

        if (verifyExecuted) {
            sb.append("\n[6] POST-SEED VERIFICATION\n");
            sb.append("Database Verification: ").append(integrityIssues.isEmpty() ? "PASS" : "WARNING").append("\n");
            sb.append("Data Integrity: ").append(dataIntegrity.containsValue(Status.FAILED) ? "FAILED" : (integrityIssues.isEmpty() ? "PASS" : "WARNING")).append("\n");
            sb.append("Duplicate Prevention: ").append(duplicatePreventionVerified ? "PASS" : "NOT RUN").append("\n");
        }

        if (!compatibilityChecks.isEmpty()) {
            sb.append("\n[7] APPLICATION COMPATIBILITY\n");
            compatibilityChecks.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        }

        if (!integrityIssues.isEmpty()) {
            sb.append("\n[INTEGRITY DETAILS]\n");
            integrityIssues.stream().limit(20).forEach(i -> sb.append(" - ").append(i).append("\n"));
            if (integrityIssues.size() > 20) {
                sb.append(" ... and ").append(integrityIssues.size() - 20).append(" more.\n");
            }
        }

        if (!diagnostics.isEmpty()) {
            sb.append("\n[DIAGNOSTICS]\n");
            diagnostics.forEach(d -> sb.append(" * ").append(d).append("\n"));
        }

        sb.append("\n[FINAL RESULT]\n");
        sb.append("Overall Status: ").append(getOverallStatus()).append("\n");
        sb.append("===============================================\n");
        return sb.toString();
    }
}
