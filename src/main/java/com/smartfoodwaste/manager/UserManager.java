
package com.smartfoodwaste.manager;

import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.model.User;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;

import org.bson.Document;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.security.MessageDigest;
import java.security.SecureRandom;

import java.util.Base64;

public class UserManager {

    private MongoDBConnection connection;
    private MongoCollection<Document> userCollection;

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    public UserManager() {

        connection = new MongoDBConnection();

        MongoDatabase database = connection.getDatabase();

        userCollection = database.getCollection("Users");
    }

    // Generate Secure Password Hash
    private String hashPassword(String password, byte[] salt)
            throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return Base64.getEncoder().encodeToString(hash);

        } finally {

            spec.clearPassword();
        }
    }

    // Generate Random Salt
    private byte[] generateSalt() {

        byte[] salt = new byte[SALT_LENGTH];

        SecureRandom random = new SecureRandom();

        random.nextBytes(salt);

        return salt;
    }

    // Register New User
    public void registerUser(User user) throws Exception {

        if (user.getUsername() == null
                || user.getUsername().trim().isEmpty()
                || user.getEmail() == null
                || user.getEmail().trim().isEmpty()
                || user.getPassword() == null
                || user.getPassword().length() < 8) {

            throw new IllegalArgumentException(
                    "Please enter valid details. Password must be at least 8 characters."
            );
        }

        long existingUser = userCollection.countDocuments(
                Filters.or(
                        Filters.eq("username", user.getUsername()),
                        Filters.eq("email", user.getEmail())
                )
        );

        if (existingUser > 0) {

            throw new IllegalArgumentException(
                    "Username or Email already exists!"
            );
        }

        byte[] salt = generateSalt();

        String passwordHash = hashPassword(
                user.getPassword(),
                salt
        );

        Document document = new Document();

        document.append("username", user.getUsername());
        document.append("email", user.getEmail());
        document.append("passwordHash", passwordHash);
        document.append(
                "passwordSalt",
                Base64.getEncoder().encodeToString(salt)
        );
        document.append("role", user.getRole());

        userCollection.insertOne(document);

        System.out.println("User Registered Successfully!");
    }

    // Login User
    public User loginUser(String emailOrUsername, String password)
            throws Exception {

        Document document = userCollection.find(
                Filters.or(
                        Filters.eq("email", emailOrUsername),
                        Filters.eq("username", emailOrUsername)
                )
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

        return new User(
                document.getString("username"),
                document.getString("email"),
                "",
                document.getString("role")
        );
    }
    
    // Promote Existing User to Admin
public boolean promoteUserToAdmin(String email) {

    if (email == null || email.trim().isEmpty()) {
        throw new IllegalArgumentException("Email is required.");
    }

    Document user = userCollection.find(
            Filters.eq("email", email.trim())
    ).first();

    if (user == null) {
        return false;
    }

    userCollection.updateOne(
            Filters.eq("email", email.trim()),
            new Document("$set", new Document("role", "Admin"))
    );

    return true;
}

    // Change Password (verifies current password first)
    public void changePassword(String username, String currentPassword, String newPassword) throws Exception {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("New password must be at least 8 characters long.");
        }

        User verified = loginUser(username, currentPassword);
        if (verified == null) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }

        byte[] newSalt = generateSalt();
        String newHash = hashPassword(newPassword, newSalt);

        userCollection.updateOne(
                Filters.eq("username", username),
                new Document("$set", new Document("passwordHash", newHash)
                        .append("passwordSalt", Base64.getEncoder().encodeToString(newSalt)))
        );
    }

    // Reset Password using Username + Email verification (Forgot Password)
    public boolean resetPassword(String username, String email, String newPassword) throws Exception {
        if (username == null || username.trim().isEmpty() || email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Username and email are required.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("New password must be at least 8 characters long.");
        }

        Document userDoc = userCollection.find(
                Filters.and(
                        Filters.eq("username", username.trim()),
                        Filters.eq("email", email.trim())
                )
        ).first();

        if (userDoc == null) {
            return false;
        }

        byte[] newSalt = generateSalt();
        String newHash = hashPassword(newPassword, newSalt);

        userCollection.updateOne(
                Filters.eq("_id", userDoc.getObjectId("_id")),
                new Document("$set", new Document("passwordHash", newHash)
                        .append("passwordSalt", Base64.getEncoder().encodeToString(newSalt)))
        );
        return true;
    }

    // Close MongoDB Connection
    public void closeConnection() {

        connection.closeConnection();
    }
}
