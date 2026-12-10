package com.yallahnsafro.controller;

import com.yallahnsafro.model.AccountRequest;
import com.yallahnsafro.model.User;
import com.yallahnsafro.service.AccountService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The account URLs used by the website (js/main.js):
 *
 *   POST /api/account/signup           { name, email, password }
 *   POST /api/account/login            { email, password }
 *   POST /api/account/change-password  { email, password, newPassword }
 *
 * Every answer is JSON:
 *   success → { "ok": true,  "user": { "id": "...", "name": "...", "email": "..." } }
 *   problem → { "ok": false, "error": "a message to show the user" }
 */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/signup")
    public Map<String, Object> signUp(@RequestBody AccountRequest request) {
        try {
            User user = accountService.signUp(request.getName(), request.getEmail(), request.getPassword());
            return success(user);
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/login")
    public Map<String, Object> logIn(@RequestBody AccountRequest request) {
        try {
            User user = accountService.logIn(request.getEmail(), request.getPassword());
            return success(user);
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/change-password")
    public Map<String, Object> changePassword(@RequestBody AccountRequest request) {
        try {
            accountService.changePassword(request.getEmail(), request.getPassword(), request.getNewPassword());
            Map<String, Object> answer = new HashMap<>();
            answer.put("ok", true);
            return answer;
        } catch (Exception e) {
            return problem(e);
        }
    }

    // ---------- helpers that build the JSON answers ----------

    /**
     * Only id, name, email and the login token go back to the browser — never the salt or the password hash.
     * The browser keeps the token and sends it when the user saves something.
     */
    private Map<String, Object> success(User user) {
        Map<String, Object> publicUser = new HashMap<>();
        publicUser.put("id", user.getId());
        publicUser.put("name", user.getName());
        publicUser.put("email", user.getEmail());

        Map<String, Object> answer = new HashMap<>();
        answer.put("ok", true);
        answer.put("user", publicUser);
        answer.put("token", user.getToken());
        return answer;
    }

    private Map<String, Object> problem(Exception e) {
        Map<String, Object> answer = new HashMap<>();
        answer.put("ok", false);
        if (e instanceof IllegalArgumentException) {
            answer.put("error", e.getMessage());            // a message written for the user
        } else {
            System.out.println("Account error: " + e);       // an unexpected problem: log it
            answer.put("error", "Something went wrong on the server. Please try again.");
        }
        return answer;
    }
}
