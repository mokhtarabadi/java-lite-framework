/*
 * Apache License 2.0
 * 
 * SPDX-License-Identifier: Apache-2.0
 * 
 * Copyright [2024] [Mohammad Reza Mokhtarabadi <mmokhtarabadi@gmail.com>]
 */
package org.example.common;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.google.gson.Gson;
import java.sql.SQLException;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.config.AppConfig;
import org.example.controller.AbstractController;
import org.example.dto.ResultDTO;
import org.example.entity.User;
import org.example.filter.AuthenticationFilter;
import org.example.filter.authorization.*;
import org.example.service.UserService;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import spark.*;

/**
 * Base class for Router tests providing common utilities and mock setups.
 *
 * This class provides:
 * - Pre-configured mocks for all Router dependencies
 * - Utility methods for creating test controllers and scenarios
 * - Common test data and fixtures
 * - Helper methods for route model validation
 */
@Slf4j
@RequiredArgsConstructor
public abstract class RouterTestBase {

    @Mock
    protected GsonResponseTransformer gsonResponseTransformer;

    @Mock
    protected TemplateEngine templateEngine;

    @Mock
    protected Localization localization;

    @Mock
    protected Gson gson;

    @Mock
    protected AppConfig appConfig;

    @Mock
    protected UserService userService;

    @Mock
    protected AuthenticationFilter authenticationFilter;

    @Mock
    protected AnonymousAllowedFilter anonymousAllowedFilter;

    @Mock
    protected DenyAllFilter denyAllFilter;

    @Mock
    protected PermitAllFilter permitAllFilter;

    protected Map<Class<?>, Object> controllers;

    protected AutoCloseable mocks;

    /**
     * Sets up the test environment with all required mocks.
     */
    public void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        controllers = new HashMap<>();
        configureCommonMocks();
    }

    /**
     * Tears down the test environment and closes all mocks.
     */
    public void tearDown() throws Exception {
        if (mocks != null) {
            mocks.close();
        }
    }

    /**
     * Configures common behavior for mocks that is used across tests.
     */
    private void configureCommonMocks() {
        when(localization.getString(any(), any())).thenReturn("Mocked Error Message");
        when(localization.getString(anyString(), anyString())).thenReturn("Mocked Localized String");
        when(templateEngine.render(any())).thenReturn("Mocked Template Render");
        when(gson.toJson(any())).thenReturn("Mocked JSON");
    }

    /**
     * Creates a Router instance with all the mocked dependencies.
     *
     * @return A Router instance ready for testing
     */
    protected Router createRouter() {
        return new Router(
                gsonResponseTransformer,
                templateEngine,
                localization,
                gson,
                appConfig,
                userService,
                authenticationFilter,
                anonymousAllowedFilter,
                denyAllFilter,
                permitAllFilter,
                controllers);
    }

    /**
     * Creates a test User entity.
     *
     * @return A User entity for testing
     */
    protected User createTestUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setEnabled(true);
        return user;
    }

    /**
     * Creates a test ResultDTO for API responses.
     *
     * @param data The data to include in the result
     * @return A ResultDTO with success status
     */
    protected <T> ResultDTO<T> createSuccessResult(T data) {
        return AbstractController.success(data);
    }

    /**
     * Creates a failed ResultDTO for API responses.
     *
     * @param errors List of error messages
     * @return A ResultDTO with failure status
     */
    protected ResultDTO<Object> createFailureResult(List<String> errors) {
        return AbstractController.failure(errors);
    }

    /**
     * Creates a mock Request with common test data.
     *
     * @return A configured mock Request
     */
    protected Request createMockRequest() {
        Request request = mock(Request.class);
        Session session = mock(Session.class);

        when(request.session(true)).thenReturn(session);
        when(request.cookie("lang")).thenReturn("en-US");
        when(request.contentType()).thenReturn("application/json");

        return request;
    }

    /**
     * Creates a mock Response.
     *
     * @return A configured mock Response
     */
    protected Response createMockResponse() {
        return mock(Response.class);
    }

    /**
     * Validates that a RouteModel has the expected properties.
     *
     * @param routeModel The route model to validate
     * @param expectedPath The expected path
     * @param expectedMethod The expected HTTP method
     * @param expectedAuth Whether authentication is expected
     * @param expectedIsApi Whether it's expected to be an API endpoint
     */
    protected void validateRouteModel(
            Router.RouteModel routeModel,
            String expectedPath,
            org.example.common.HTTPMethod expectedMethod,
            boolean expectedAuth,
            boolean expectedIsApi) {
        assertNotNull(routeModel, "RouteModel should not be null");
        assertEquals(expectedPath, routeModel.getPath(), "Path should match expected");
        assertEquals(expectedMethod, routeModel.getMethod(), "HTTP method should match expected");
        assertEquals(
                expectedAuth, routeModel.isRequireAuthentication(), "Authentication requirement should match expected");
        assertEquals(expectedIsApi, routeModel.isAPI(), "API flag should match expected");
    }

    /**
     * Creates a test controller with specific endpoint configuration.
     *
     * @param <T> The type of controller
     * @param controllerClass The controller class
     * @param instance The controller instance
     * @return The controller instance
     */
    protected <T> T registerController(Class<T> controllerClass, T instance) {
        controllers.put(controllerClass, instance);
        return instance;
    }

    /**
     * Creates a SQL exception for testing error handling.
     *
     * @param message The exception message
     * @return A SQLException with the specified message
     */
    protected SQLException createSQLException(String message) {
        return new SQLException(message);
    }

    /**
     * Creates a JSON parse exception for testing error handling.
     *
     * @param message The exception message
     * @return A JsonParseException with the specified message
     */
    protected com.google.gson.JsonParseException createJsonParseException(String message) {
        return new com.google.gson.JsonParseException(message);
    }

    /**
     * Sets up localization mock to return specific strings for specific locales.
     *
     * @param locale The locale to configure
     * @param key The message key
     * @param value The message value
     */
    protected void configureLocalization(String locale, String key, String value) {
        when(localization.getString(eq(locale), eq(key))).thenReturn(value);
    }

    /**
     * Configures the app config mock with a default locale.
     *
     * @param defaultLocale The default locale to set
     */
    protected void configureDefaultLocale(String defaultLocale) {
        when(appConfig.getDefaultLocale()).thenReturn(defaultLocale);
    }

    /**
     * Sets up a user service mock to return a specific user.
     *
     * @param userId The user ID
     * @param user The user to return
     */
    protected void configureUserService(UUID userId, User user) {
        when(userService.get(eq(userId))).thenReturn(user);
    }
}
