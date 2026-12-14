package com.trainreservation.service;

import com.trainreservation.dao.UserDAO;
import com.trainreservation.model.User;
import com.trainreservation.util.PasswordHasher;
import com.trainreservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Handles user registration and login with salted password hashing.
 */
public class AuthService {

    private final UserDAO userDAO;

    public AuthService() {
        this(new UserDAO());
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Validates registration details, hashes the password, and saves the new user.
     */
    public User register(String fullName, String username, String email, String phone,
                         String password, String confirmPassword) throws SQLException {
        String validName = ValidationUtil.validateFullName(fullName, "Full name");
        String validUsername = ValidationUtil.validateUsername(username);
        String validEmail = ValidationUtil.validateEmail(email);
        String validPhone = ValidationUtil.validatePhone(phone, "Phone number");
        String validPassword = ValidationUtil.validatePassword(password);

        if (!validPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password and confirm password do not match.");
        }
        if (userDAO.existsByUsername(validUsername)) {
            throw new IllegalArgumentException("Username '" + validUsername + "' is already taken.");
        }
        if (userDAO.existsByEmail(validEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String hash = PasswordHasher.hash(validPassword);
        User user = new User(validName, validUsername, validEmail, validPhone, hash);
        userDAO.insert(user);
        return user;
    }

    /**
     * Authenticates a user by username and plain password.
     */
    public User login(String username, String password) throws SQLException {
        String validUsername = ValidationUtil.requireNonBlank(username, "Username");
        String validPassword = ValidationUtil.requireNonBlank(password, "Password");

        Optional<User> userOpt = userDAO.findByUsername(validUsername);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        User user = userOpt.get();
        if (!PasswordHasher.verify(validPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password.");
        }
        return user;
    }
}
