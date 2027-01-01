package com.smartfoodwaste.seed;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * CLI entry point for database health checks, validation, idempotent seeding, and verification.
 */
public class DatabaseSeeder {

    public static void main(String[] args) {
        String command = (args != null && args.length > 0) ? args[0].trim().toLowerCase() : "help";
        boolean dryRun = args != null && args.length > 1 && "--dry-run".equalsIgnoreCase(args[1].trim());

        if ("help".equals(command) || "-h".equals(command) || "--help".equals(command)) {
            printHelp();
            return;
        }

        SeedReport report = new SeedReport();
        DatabaseHealthChecker healthChecker = new DatabaseHealthChecker();
        DatabaseSeederService seederService = new DatabaseSeederService();
        List<MongoClient> clientHolder = new ArrayList<>();

        try {
            MongoDatabase db = healthChecker.checkConfigAndConnect(report, ".env", clientHolder);
            if (db == null || report.hasConnectionFailure()) {
                System.out.println(report.formatTerminalReport());
                System.exit(1);
                return;
            }

            switch (command) {
                case "check" -> {
                    healthChecker.validateDatabaseState(db, report);
                }
                case "seed" -> {
                    healthChecker.validateDatabaseState(db, report);
                    seederService.seed(db, report, dryRun);
                }
                case "verify" -> {
                    report.setVerifyExecuted(true);
                    healthChecker.validateDatabaseState(db, report);
                    seederService.runCompatibilityChecks(report);
                }
                case "all" -> {
                    healthChecker.validateDatabaseState(db, report);
                    seederService.seed(db, report, false);
                    report.setVerifyExecuted(true);
                    healthChecker.validateDatabaseState(db, report);
                    // Verify idempotency via dry-run check
                    SeedReport dryCheck = new SeedReport();
                    seederService.seed(db, dryCheck, true);
                    boolean zeroNewInserts = dryCheck.getUsersInserted() == 0
                            && dryCheck.getFoodsInserted() == 0
                            && dryCheck.getDonationsInserted() == 0
                            && dryCheck.getWasteInserted() == 0
                            && dryCheck.getShoppingInserted() == 0
                            && dryCheck.getSettingsInserted() == 0;
                    report.setDuplicatePreventionVerified(zeroNewInserts);
                    seederService.runCompatibilityChecks(report);
                }
                default -> {
                    System.err.println("Unknown command: " + command);
                    printHelp();
                    System.exit(1);
                    return;
                }
            }

            System.out.println(report.formatTerminalReport());
            if ("FAILED".equals(report.getOverallStatus())) {
                System.exit(1);
            }
        } finally {
            for (MongoClient client : clientHolder) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void printHelp() {
        System.out.println("""
                ===============================================
                 SMART FOOD WASTE REDUCER - DATABASE SEEDER CLI
                ===============================================
                Available commands:
                  check            Run project, connection, and collection health checks
                  seed --dry-run   Simulate seeding without modifying MongoDB
                  seed             Insert demo users, food, donations, waste, lists & settings
                  verify           Validate database integrity and application compatibility
                  all              Run check + seed + verify + duplicate-prevention check
                  help             Display this help message
                """);
    }
}
