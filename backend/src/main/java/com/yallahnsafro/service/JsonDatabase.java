package com.yallahnsafro.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.yallahnsafro.model.Database;
import com.yallahnsafro.model.FlightRoute;
import com.yallahnsafro.model.User;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Our "database": the file data/db.json.
 *
 * When the application starts, the whole file is read into memory (a Database object).
 * Every time something changes (for example a new account), the whole file is written again.
 *
 * The methods are "synchronized": if two people sign up at exactly the same moment,
 * Java makes the second one wait until the first one is finished, so the file never gets mixed up.
 */
@Service
public class JsonDatabase {

    private final File file;
    private final ObjectMapper jsonMapper = new ObjectMapper();
    private Database database;

    public JsonDatabase(@Value("${app.database-file}") String filePath) throws IOException {
        this.file = new File(filePath);

        // Write the file nicely indented, and leave out empty (null) values.
        jsonMapper.enable(SerializationFeature.INDENT_OUTPUT);
        jsonMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        if (file.exists()) {
            database = jsonMapper.readValue(file, Database.class);
        } else {
            database = new Database();
            save();
        }
        System.out.println("Database file: " + file.getAbsolutePath()
                + " (" + database.getUsers().size() + " users, " + database.getFlights().size() + " flight routes)");
    }

    public synchronized List<FlightRoute> getFlights() {
        return database.getFlights();
    }

    public synchronized String getNote() {
        return database.getNote();
    }

    /** Returns the user with this email, or null if there is none. */
    public synchronized User findUserByEmail(String email) {
        for (User user : database.getUsers()) {
            if (user.getEmail().equalsIgnoreCase(email)) {
                return user;
            }
        }
        return null;
    }

    /** Returns the user who owns this login token, or null if there is none. */
    public synchronized User findUserByToken(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        for (User user : database.getUsers()) {
            if (token.equals(user.getToken())) {
                return user;
            }
        }
        return null;
    }

    public synchronized void addUser(User user) throws IOException {
        database.getUsers().add(user);
        save();
    }

    /** Call this after changing a user (for example a new password). */
    public synchronized void save() throws IOException {
        // First write to a temporary file, then replace the real file.
        // That way, if the computer crashes while writing, db.json is never left half-written.
        File parentFolder = file.getAbsoluteFile().getParentFile();
        parentFolder.mkdirs();
        File temporaryFile = new File(parentFolder, file.getName() + ".tmp");
        jsonMapper.writeValue(temporaryFile, database);
        Files.move(temporaryFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
