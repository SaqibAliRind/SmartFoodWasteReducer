package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import org.bson.Document;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class UserManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> userCollection;

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    public UserManager() {
        connection = new MongoDBConnection();
        MongoDatabase database = connection.getDatabase();
        userCollection = database.getCollection("Users");
    }

    private void requireAdmin() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Administrators can manage users.");
        }
    }

    private String hashPassword(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } finally {
            spec.clearPassword();
        }
    }

    private byte[] generateSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    /**
     * Public registration: only REGULAR_USER and FOOD_DONOR are permitted.
     */
    public void registerUser(User user) throws Exception {
        Role requestedRole = user.getRoleEnum();
        if (requestedRole == Role.ADMIN) {
            throw new SecurityException("Public registration cannot create Administrator accounts.");
        }
        insertUserDocument(user, requestedRole);
    }

    /**
     * Admin-only user creation (can assign ADMIN, REGULAR_USER, or FOOD_DONOR).
     */
    public void createUserByAdmin(User user) throws Exception {
        requireAdmin();
        insertUserDocument(user, user.getRoleEnum());
    }

    private void insertUserDocument(User user, Role role) throws Exception {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()
                || user.getEmail() == null || user.getEmail().trim().isEmpty()
                || user.getPassword() == null || user.getPassword().length() < 8) {
            throw new IllegalArgumentException(
                    "Please enter valid details. Password must be at least 8 characters."
            );
        }

        String username = user.getUsername().trim();
        String email = user.getEmail().trim();

        long existingUser = userCollection.countDocuments(
                Filters.or(Filters.eq("username", username), Filters.eq("email", email))
        );
        if (existingUser > 0) {
            throw new IllegalArgumentException("Username or Email already exists!");
        }

        byte[] salt = generateSalt();
        String passwordHash = hashPassword(user.getPassword(), salt);
        String now = Instant.now().toString();

        Document document = new Document()
                .append("fullName", user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName().trim() : username)
                .append("username", username)
                .append("email", email)
                .append("phone", user.getPhone() != null ? user.getPhone().trim() : "")
                .append("passwordHash", passwordHash)
                .append("passwordSalt", Base64.getEncoder().encodeToString(salt))
                .append("role", role.getDbValue())
                .append("accountStatus", AccountStatus.ACTIVE.getDbValue())
                .append("createdAt", now)
                .append("updatedAt", now)
                .append("expiryNotificationsEnabled", user.isExpiryNotificationsEnabled())
                .append("lowStockNotificationsEnabled", user.isLowStockNotificationsEnabled());

        userCollection.insertOne(document);
    }

    /**
     * Authenticates user, checks account status, and returns the appropriate User subclass.
     */
    public User loginUser(String emailOrUsername, String password) throws Exception {
        Document document = userCollection.find(
                Filters.or(Filters.eq("email", emailOrUsername), Filters.eq("username", emailOrUsername))
        ).first();

        if (document == null) {
            return null;
        }

        String savedHash = document.getString("passwordHash");
        String savedSalt = document.getString("passwordSalt");
        byte[] salt = Base64.getDecoder().decode(savedSalt);
        String enteredHash = hashPassword(password, salt);

        boolean passwordMatches = MessageDigest.isEqual(
                Base64.getDecoder().decode(savedHash),
                Base64.getDecoder().decode(enteredHash)
        );
        if (!passwordMatches) {
            return null;
        }

        AccountStatus status = AccountStatus.fromString(document.getString("accountStatus"));
        if (status == AccountStatus.INACTIVE) {
            throw new SecurityException("Your account is currently INACTIVE. Please contact an Administrator.");
        }
        if (status == AccountStatus.SUSPENDED) {
            throw new SecurityException("Your account has been SUSPENDED. Please contact an Administrator.");
        }

        return UserFactory.fromDocument(document);
    }

    public List<User> getAllUsers() {
        requireAdmin();
        List<User> list = new ArrayList<>();
        for (Document doc : userCollection.find()) {
            User u = UserFactory.fromDocument(doc);
            if (u != null) {
                list.add(u);
            }
        }
        return list;
    }

    public void updateUserByAdmin(String targetUsername, String fullName, String email, String phone,
                                  Role newRole, AccountStatus newStatus) {
        requireAdmin();

        User current = UserSession.getCurrentUser();
        boolean isSelf = current != null && current.getUsername().equalsIgnoreCase(targetUsername);
        if (isSelf) {
            if (newRole != Role.ADMIN) {
                throw new IllegalArgumentException("You cannot demote your own Administrator role.");
            }
            if (newStatus != AccountStatus.ACTIVE) {
                throw new IllegalArgumentException("You cannot deactivate or suspend your own active session.");
            }
        }

        Document existing = userCollection.find(Filters.eq("username", targetUsername)).first();
        if (existing == null) {
            throw new IllegalArgumentException("User not found: " + targetUsername);
        }

        Role oldRole = Role.fromString(existing.getString("role"));
        AccountStatus oldStatus = AccountStatus.fromString(existing.getString("accountStatus"));
        boolean losingActiveAdmin = (oldRole == Role.ADMIN && oldStatus == AccountStatus.ACTIVE)
                && (newRole != Role.ADMIN || newStatus != AccountStatus.ACTIVE);
        if (losingActiveAdmin && countActiveAdmins() <= 1) {
            throw new IllegalArgumentException("Cannot remove or deactivate the last active Administrator.");
        }

        userCollection.updateOne(
                Filters.eq("username", targetUsername),
                new Document("$set", new Document("fullName", fullName.trim())
                        .append("email", email.trim())
                        .append("phone", phone != null ? phone.trim() : "")
                        .append("role", newRole.getDbValue())
                        .append("accountStatus", newStatus.getDbValue())
                        .append("updatedAt", Instant.now().toString()))
        );
    }

    public void updateAccountStatus(String targetUsername, AccountStatus newStatus) {
        requireAdmin();
        User current = UserSession.getCurrentUser();
        if (current != null && current.getUsername().equalsIgnoreCase(targetUsername) && newStatus != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("You cannot deactivate or suspend your own account.");
        }

        Document existing = userCollection.find(Filters.eq("username", targetUsername)).first();
        if (existing == null) {
            throw new IllegalArgumentException("User not found.");
        }
        Role role = Role.fromString(existing.getString("role"));
        AccountStatus oldStatus = AccountStatus.fromString(existing.getString("accountStatus"));
        if (role == Role.ADMIN && oldStatus == AccountStatus.ACTIVE && newStatus != AccountStatus.ACTIVE
                && countActiveAdmins() <= 1) {
            throw new IllegalArgumentException("Cannot deactivate or suspend the last active Administrator.");
        }

        userCollection.updateOne(
                Filters.eq("username", targetUsername),
                new Document("$set", new Document("accountStatus", newStatus.getDbValue())
                        .append("updatedAt", Instant.now().toString()))
        );
    }

    public void deleteUser(String targetUsername) {
        requireAdmin();
        User current = UserSession.getCurrentUser();
        if (current != null && current.getUsername().equalsIgnoreCase(targetUsername)) {
            throw new IllegalArgumentException("You cannot delete your own currently logged-in account.");
        }

        Document existing = userCollection.find(Filters.eq("username", targetUsername)).first();
        if (existing == null) {
            throw new IllegalArgumentException("User not found.");
        }
        Role role = Role.fromString(existing.getString("role"));
        AccountStatus status = AccountStatus.fromString(existing.getString("accountStatus"));
        if (role == Role.ADMIN && status == AccountStatus.ACTIVE && countActiveAdmins() <= 1) {
            throw new IllegalArgumentException("Cannot delete the last active Administrator.");
        }

        userCollection.deleteOne(Filters.eq("username", targetUsername));
    }

    private long countActiveAdmins() {
        long count = 0;
        for (Document doc : userCollection.find()) {
            Role r = Role.fromString(doc.getString("role"));
            AccountStatus s = AccountStatus.fromString(doc.getString("accountStatus"));
            if (r == Role.ADMIN && s == AccountStatus.ACTIVE) {
                count++;
            }
        }
        return count;
    }

    public void updateOwnProfile(String username, String fullName, String email, String phone) {
        if (!UserSession.isLoggedIn() || !UserSession.getCurrentUser().getUsername().equalsIgnoreCase(username)) {
            throw new SecurityException("Unauthorized profile update.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email == null || !email.trim().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        String cleanEmail = email.trim();
        Document duplicate = userCollection.find(
                Filters.and(
                        Filters.eq("email", cleanEmail),
                        Filters.ne("username", UserSession.getCurrentUser().getUsername())
                )
        ).first();
        if (duplicate != null) {
            throw new IllegalArgumentException("Email address is already in use by another account.");
        }

        userCollection.updateOne(
                Filters.eq("username", UserSession.getCurrentUser().getUsername()),
                new Document("$set", new Document("fullName", fullName.trim())
                        .append("email", cleanEmail)
                        .append("phone", phone != null ? phone.trim() : "")
                        .append("updatedAt", Instant.now().toString()))
        );
    }

    public boolean promoteUserToAdmin(String email) {
        requireAdmin();
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }
        Document user = userCollection.find(Filters.eq("email", email.trim())).first();
        if (user == null) {
            return false;
        }
        userCollection.updateOne(
                Filters.eq("email", email.trim()),
                new Document("$set", new Document("role", Role.ADMIN.getDbValue())
                        .append("updatedAt", Instant.now().toString()))
        );
        return true;
    }

    public void changePassword(String username, String currentPassword, String newPassword) throws Exception {
        if (!UserSession.isLoggedIn() || !UserSession.getCurrentUser().getUsername().equalsIgnoreCase(username)) {
            throw new SecurityException("Unauthorized password change.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("New password must be at least 8 characters long.");
        }
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("New password must be different from your current password.");
        }
        User verified = loginUser(UserSession.getCurrentUser().getUsername(), currentPassword);
        if (verified == null) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        byte[] newSalt = generateSalt();
        String newHash = hashPassword(newPassword, newSalt);
        userCollection.updateOne(
                Filters.eq("username", UserSession.getCurrentUser().getUsername()),
                new Document("$set", new Document("passwordHash", newHash)
                        .append("passwordSalt", Base64.getEncoder().encodeToString(newSalt))
                        .append("updatedAt", Instant.now().toString()))
        );
    }

    public boolean resetPassword(String username, String email, String newPassword) throws Exception {
        if (username == null || username.trim().isEmpty() || email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Username and email are required.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("New password must be at least 8 characters long.");
        }
        Document userDoc = userCollection.find(
                Filters.and(Filters.eq("username", username.trim()), Filters.eq("email", email.trim()))
        ).first();
        if (userDoc == null) {
            return false;
        }
        byte[] newSalt = generateSalt();
        String newHash = hashPassword(newPassword, newSalt);
        userCollection.updateOne(
                Filters.eq("_id", userDoc.getObjectId("_id")),
                new Document("$set", new Document("passwordHash", newHash)
                        .append("passwordSalt", Base64.getEncoder().encodeToString(newSalt))
                        .append("updatedAt", Instant.now().toString()))
        );
        return true;
    }

    public void closeConnection() {
        connection.closeConnection();
    }
}
