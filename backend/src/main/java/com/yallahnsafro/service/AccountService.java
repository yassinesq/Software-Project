package com.yallahnsafro.service;

import com.yallahnsafro.model.User;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Service;

/**
 * Sign up, log in and change password.
 *
 * When something is wrong (email already used, wrong password...), the methods throw an
 * IllegalArgumentException with a message the website can show to the user.
 *
 * Passwords are never saved as they are. We save a "hash": the password mixed with a random
 * salt and scrambled many times (PBKDF2). Nobody can turn a hash back into the password,
 * but we can check a password by hashing it again and comparing the results.
 */
@Service
public class AccountService {

    public static final int MIN_PASSWORD_LENGTH = 6;

    private final JsonDatabase database;

    // Spring gives us the JsonDatabase automatically (this is called "dependency injection").
    public AccountService(JsonDatabase database) {
        this.database = database;
    }

    public User signUp(String name, String email, String password) throws IOException {
        name = clean(name);
        email = clean(email).toLowerCase();

        if (name.length() < 2) {
            throw new IllegalArgumentException("Please enter your name.");
        }
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        checkPasswordLength(password);
        if (database.findUserByEmail(email) != null) {
            throw new IllegalArgumentException("An account with this email already exists — log in instead.");
        }

        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setName(name);
        user.setEmail(email);
        user.setSalt(newSalt());
        user.setPasswordHash(hashPassword(password, user.getSalt()));
        user.setCreatedAt(LocalDate.now().toString());
        user.setToken(newToken());

        database.addUser(user);   // this writes the new account into data/db.json
        return user;
    }

    public User logIn(String email, String password) throws IOException {
        User user = database.findUserByEmail(clean(email));
        if (user == null || !passwordMatches(user, password)) {
            // Same message in both cases, so nobody can find out which emails have an account.
            throw new IllegalArgumentException("That email and password don't match.");
        }
        // Accounts created before tokens existed get one now.
        if (user.getToken() == null) {
            user.setToken(newToken());
            database.save();
        }
        return user;
    }

    public void changePassword(String email, String currentPassword, String newPassword) throws IOException {
        User user = database.findUserByEmail(clean(email));
        if (user == null || !passwordMatches(user, currentPassword)) {
            throw new IllegalArgumentException("Your current password isn't right.");
        }
        checkPasswordLength(newPassword);
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("Choose a password different from your current one.");
        }

        user.setSalt(newSalt());
        user.setPasswordHash(hashPassword(newPassword, user.getSalt()));
        database.save();   // write the new password hash into data/db.json
    }

    // ---------- small helpers ----------

    private boolean passwordMatches(User user, String password) {
        if (password == null) {
            return false;
        }
        String hash = hashPassword(password, user.getSalt());
        // MessageDigest.isEqual compares two texts safely (always takes the same time).
        return MessageDigest.isEqual(hash.getBytes(), user.getPasswordHash().getBytes());
    }

    private void checkPasswordLength(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
    }

    private boolean isValidEmail(String email) {
        // Simple check: something@something.something, with no spaces.
        return email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    }

    private String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.trim();
    }

    /** A long random secret that proves who is logged in (see MyDataService). */
    private String newToken() {
        byte[] token = new byte[32];
        new SecureRandom().nextBytes(token);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
    }

    /** 16 random bytes, written as text. Every user gets a different salt. */
    private String newSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /** PBKDF2 = a standard, slow-on-purpose way to hash passwords (built into Java). */
    static String hashPassword(String password, String salt) {
        try {
            byte[] saltBytes = Base64.getDecoder().decode(salt);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, 100000, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Could not hash the password", e);
        }
    }
}
