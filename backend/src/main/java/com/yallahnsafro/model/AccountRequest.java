package com.yallahnsafro.model;

/**
 * What the website sends for sign up, login and change password.
 * Spring fills this object from the JSON the browser sends, for example:
 *
 *   { "name": "Salma", "email": "salma@example.com", "password": "secret1" }
 *
 * Fields that a form does not use simply stay empty (null).
 */
public class AccountRequest {

    private String name;          // sign up only
    private String email;
    private String password;      // for change password: the CURRENT password
    private String newPassword;   // change password only

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
