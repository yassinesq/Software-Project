package com.yallahnsafro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yallahnsafro.model.User;
import com.yallahnsafro.service.AccountService;
import com.yallahnsafro.service.JsonDatabase;
import java.io.File;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** Checks sign up, log in and change password, using a temporary JSON file. */
class AccountServiceTest {

    private File newEmptyDatabaseFile() throws Exception {
        File file = File.createTempFile("test-db", ".json");
        file.delete();            // start with no file: JsonDatabase creates an empty one
        file.deleteOnExit();
        return file;
    }

    @Test
    void signUpWritesTheAccountIntoTheJsonFile() throws Exception {
        File file = newEmptyDatabaseFile();
        AccountService accounts = new AccountService(new JsonDatabase(file.getPath()));

        User user = accounts.signUp("Salma Benali", "Salma@Example.com", "secret1");

        assertNotNull(user.getId());
        assertEquals("salma@example.com", user.getEmail());
        String fileText = Files.readString(file.toPath());
        assertTrue(fileText.contains("salma@example.com"), "the account is saved in the file");
        assertFalse(fileText.contains("secret1"), "the password itself is never saved");
    }

    @Test
    void accountsAreStillThereAfterARestart() throws Exception {
        File file = newEmptyDatabaseFile();
        new AccountService(new JsonDatabase(file.getPath())).signUp("Salma", "salma@example.com", "secret1");

        // A new JsonDatabase reads the file again, like when the app restarts.
        AccountService afterRestart = new AccountService(new JsonDatabase(file.getPath()));
        assertEquals("Salma", afterRestart.logIn("salma@example.com", "secret1").getName());
    }

    @Test
    void wrongPasswordOrUnknownEmailCannotLogIn() throws Exception {
        AccountService accounts = new AccountService(new JsonDatabase(newEmptyDatabaseFile().getPath()));
        accounts.signUp("Salma", "salma@example.com", "secret1");

        assertThrows(IllegalArgumentException.class, () -> accounts.logIn("salma@example.com", "wrong-password"));
        assertThrows(IllegalArgumentException.class, () -> accounts.logIn("nobody@example.com", "secret1"));
    }

    @Test
    void sameEmailCannotSignUpTwice() throws Exception {
        AccountService accounts = new AccountService(new JsonDatabase(newEmptyDatabaseFile().getPath()));
        accounts.signUp("Salma", "salma@example.com", "secret1");

        assertThrows(IllegalArgumentException.class, () -> accounts.signUp("Other", "SALMA@example.com", "secret2"));
    }

    @Test
    void badSignUpDetailsAreRefused() throws Exception {
        AccountService accounts = new AccountService(new JsonDatabase(newEmptyDatabaseFile().getPath()));

        assertThrows(IllegalArgumentException.class, () -> accounts.signUp("S", "salma@example.com", "secret1"));
        assertThrows(IllegalArgumentException.class, () -> accounts.signUp("Salma", "not-an-email", "secret1"));
        assertThrows(IllegalArgumentException.class, () -> accounts.signUp("Salma", "salma@example.com", "123"));
    }

    @Test
    void changePasswordNeedsTheCurrentPassword() throws Exception {
        AccountService accounts = new AccountService(new JsonDatabase(newEmptyDatabaseFile().getPath()));
        accounts.signUp("Salma", "salma@example.com", "secret1");

        assertThrows(IllegalArgumentException.class,
                () -> accounts.changePassword("salma@example.com", "wrong-password", "newsecret"));

        accounts.changePassword("salma@example.com", "secret1", "newsecret");
        assertThrows(IllegalArgumentException.class, () -> accounts.logIn("salma@example.com", "secret1"));
        assertEquals("Salma", accounts.logIn("salma@example.com", "newsecret").getName());
    }
}
