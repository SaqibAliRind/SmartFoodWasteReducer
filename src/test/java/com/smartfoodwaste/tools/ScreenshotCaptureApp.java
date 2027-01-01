package com.smartfoodwaste.tools;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.seed.DatabaseSeederService;
import com.smartfoodwaste.ui.controller.DashboardController;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public class ScreenshotCaptureApp extends Application {

    private static final Path OUT = Path.of("SmartFoodWasteReducer_Final_Deliverables", "Screenshots");

    @Override
    public void start(Stage stage) throws Exception {
        SceneManager.setPrimaryStage(stage);
        stage.setWidth(1280);
        stage.setHeight(800);
        stage.show();

        new Thread(() -> {
            try {
                // 1. Login & Registration (Light)
                captureScene(stage, "/fxml/login.fxml", OUT.resolve("Authentication/01-login.png"), false);
                captureScene(stage, "/fxml/register.fxml", OUT.resolve("Authentication/02-registration.png"), false);

                UserManager um = new UserManager();
                try {
                    // 2. Admin session
                    User admin = um.loginUser(DatabaseSeederService.ADMIN_USER, DatabaseSeederService.ADMIN_PASS);
                    UserSession.setCurrentUser(admin);
                    DashboardController adminDash = loadDashboard(stage, false);
                    snap(stage, OUT.resolve("Dashboards/03-admin-dashboard.png"));

                    runAndWait(() -> adminDash.openUserManagement());
                    snap(stage, OUT.resolve("Inventory/06-user-management.png"));

                    runAndWait(() -> adminDash.openInventory());
                    snap(stage, OUT.resolve("Inventory/07-food-inventory.png"));

                    runAndWait(() -> adminDash.openAddFood());
                    snap(stage, OUT.resolve("Inventory/08-add-food.png"));

                    runAndWait(() -> adminDash.openExpiry());
                    snap(stage, OUT.resolve("Inventory/09-expiry-tracking.png"));

                    runAndWait(() -> adminDash.openSuggestions());
                    snap(stage, OUT.resolve("Inventory/10-smart-suggestions.png"));

                    runAndWait(() -> adminDash.openDonation());
                    snap(stage, OUT.resolve("Donations/11-donations.png"));

                    runAndWait(() -> adminDash.openDonationHistory());
                    snap(stage, OUT.resolve("Donations/12-donation-history.png"));

                    runAndWait(() -> adminDash.openWasteTracking());
                    snap(stage, OUT.resolve("Waste/13-waste-tracking.png"));

                    runAndWait(() -> adminDash.openRecipes());
                    snap(stage, OUT.resolve("Recipes/14-recipe-suggestions.png"));

                    runAndWait(() -> adminDash.openShoppingList());
                    snap(stage, OUT.resolve("Recipes/15-shopping-list.png"));

                    runAndWait(() -> adminDash.openAnalytics());
                    Thread.sleep(1500);
                    snap(stage, OUT.resolve("Analytics/16-food-analytics.png"));

                    runAndWait(() -> adminDash.handleGeneratePdf());
                    snap(stage, OUT.resolve("Analytics/17-pdf-reports.png"));

                    runAndWait(() -> adminDash.openProfile());
                    snap(stage, OUT.resolve("Settings/18-user-profile.png"));

                    runAndWait(() -> adminDash.openSettings());
                    snap(stage, OUT.resolve("Settings/19-settings-light.png"));

                    // Dark Mode captures (verifying our contrast fixes!)
                    runAndWait(() -> {
                        SceneManager.setDarkMode(true);
                        adminDash.openDashboardHome();
                    });
                    snap(stage, OUT.resolve("Settings/20-dark-theme-dashboard.png"));

                    runAndWait(() -> adminDash.openExpiry());
                    snap(stage, OUT.resolve("Settings/21-dark-theme-expiry.png"));

                    runAndWait(() -> adminDash.openSuggestions());
                    snap(stage, OUT.resolve("Settings/22-dark-theme-suggestions.png"));

                    runAndWait(() -> SceneManager.setDarkMode(false));

                    // 3. Regular User Dashboard
                    User reg = um.loginUser("seed_user1", DatabaseSeederService.USER_PASS);
                    UserSession.setCurrentUser(reg);
                    loadDashboard(stage, false);
                    snap(stage, OUT.resolve("Dashboards/04-regular-user-dashboard.png"));

                    // 4. Food Donor Dashboard
                    User donor = um.loginUser("seed_donor1", DatabaseSeederService.DONOR_PASS);
                    UserSession.setCurrentUser(donor);
                    loadDashboard(stage, false);
                    snap(stage, OUT.resolve("Dashboards/05-food-donor-dashboard.png"));
                } finally {
                    um.closeConnection();
                    UserSession.logout();
                }

                System.out.println("ALL SCREENSHOTS CAPTURED SUCCESSFULLY!");
            } catch (Exception ex) {
                ex.printStackTrace();
            } finally {
                Platform.exit();
            }
        }).start();
    }

    private void captureScene(Stage stage, String fxml, Path out, boolean dark) throws Exception {
        runAndWait(() -> {
            try {
                Parent root = FXMLLoader.load(getClass().getResource(fxml));
                Scene scene = new Scene(root, 1280, 800);
                SceneManager.setDarkMode(dark);
                SceneManager.applyStylesheet(scene);
                stage.setScene(scene);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        snap(stage, out);
    }

    private DashboardController loadDashboard(Stage stage, boolean dark) throws Exception {
        final DashboardController[] holder = new DashboardController[1];
        runAndWait(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/dashboard.fxml"));
                Parent root = loader.load();
                holder[0] = loader.getController();
                Scene scene = new Scene(root, 1280, 800);
                SceneManager.setDarkMode(dark);
                SceneManager.applyStylesheet(scene);
                stage.setScene(scene);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        return holder[0];
    }

    private void runAndWait(Runnable action) throws Exception {
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } finally {
                latch.countDown();
            }
        });
        latch.await();
        Thread.sleep(700);
    }

    private void snap(Stage stage, Path out) throws Exception {
        Files.createDirectories(out.getParent());
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                WritableImage fxImg = stage.getScene().snapshot(null);
                int w = (int) fxImg.getWidth();
                int h = (int) fxImg.getHeight();
                BufferedImage bImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                PixelReader pr = fxImg.getPixelReader();
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        bImg.setRGB(x, y, pr.getArgb(x, y));
                    }
                }
                ImageIO.write(bImg, "png", out.toFile());
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                latch.countDown();
            }
        });
        latch.await();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
