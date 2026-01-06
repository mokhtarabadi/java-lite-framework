/*
 * Apache License 2.0
 * 
 * SPDX-License-Identifier: Apache-2.0
 * 
 * Copyright [2024] [Mohammad Reza Mokhtarabadi <mmokhtarabadi@gmail.com>]
 */
package org.example.config;

import static org.mockito.Mockito.*;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.Role;
import org.example.entity.User;

/**
 * Test configuration for Router integration tests.
 *
 * This class provides:
 * - In-memory user and role storage for testing
 * - Mock implementations for complex dependencies
 * - Test data generators
 * - Common test scenarios
 */
@Slf4j
@Data
@EqualsAndHashCode(callSuper = true)
public class TestAppConfig extends AppConfig {

    private final ConcurrentMap<UUID, User> testUsers = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Role> testRoles = new ConcurrentHashMap<>();

    public TestAppConfig() {
        super();
        initializeTestData();
    }

    private void initializeTestData() {
        // Create test roles
        Role adminRole = new Role();
        adminRole.setName("ADMIN");
        adminRole.setDescription("Administrator role");
        testRoles.put("ADMIN", adminRole);

        Role userRole = new Role();
        userRole.setName("USER");
        userRole.setDescription("Regular user role");
        testRoles.put("USER", userRole);

        Role guestRole = new Role();
        guestRole.setName("GUEST");
        guestRole.setDescription("Guest role");
        testRoles.put("GUEST", guestRole);

        // Create test users
        User adminUser = createTestUser("admin", "admin@test.com", "ADMIN");
        testUsers.put(adminUser.getId(), adminUser);

        User regularUser = createTestUser("user", "user@test.com", "USER");
        testUsers.put(regularUser.getId(), regularUser);

        User guestUser = createTestUser("guest", "guest@test.com", "GUEST");
        testUsers.put(guestUser.getId(), guestUser);

        // Set default locale
        when(getDefaultLocale()).thenReturn("en-US");
    }

    private User createTestUser(String username, String email, String roleName) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(username);
        user.setEmail(email);
        user.setEnabled(true);
        user.setPassword("hashed_password"); // Mock hashed password

        Role role = testRoles.get(roleName);
        if (role != null) {
            user.getRoles().add(role);
        }

        return user;
    }

    /**
     * Gets a test user by username.
     *
     * @param username The username
     * @return The user, or null if not found
     */
    public User getTestUser(String username) {
        return testUsers.values().stream()
                .filter(user -> username.equals(user.getUsername()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Gets a test user by ID.
     *
     * @param id The user ID
     * @return The user, or null if not found
     */
    public User getTestUser(UUID id) {
        return testUsers.get(id);
    }

    /**
     * Adds a new test user.
     *
     * @param user The user to add
     */
    public void addTestUser(User user) {
        testUsers.put(user.getId(), user);
    }

    /**
     * Removes a test user.
     *
     * @param id The user ID to remove
     */
    public void removeTestUser(UUID id) {
        testUsers.remove(id);
    }

    /**
     * Gets a test role by name.
     *
     * @param name The role name
     * @return The role, or null if not found
     */
    public Role getTestRole(String name) {
        return testRoles.get(name);
    }

    /**
     * Clears all test data and reinitializes.
     */
    public void reset() {
        testUsers.clear();
        testRoles.clear();
        initializeTestData();
    }
}
