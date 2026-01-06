/*
 * Apache License 2.0
 * 
 * SPDX-License-Identifier: Apache-2.0
 * 
 * Copyright [2024] [Mohammad Reza Mokhtarabadi <mmokhtarabadi@gmail.com>]
 */
package org.example.common;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.google.gson.Gson;
import java.sql.SQLException;
import java.util.*;
import lombok.*;
import org.example.annoation.*;
import org.example.annoation.authorization.*;
import org.example.config.AppConfig;
import org.example.controller.AbstractController;
import org.example.dto.ResultDTO;
import org.example.exception.*;
import org.example.filter.AuthenticationFilter;
import org.example.filter.authorization.*;
import org.example.service.UserService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.*;
import spark.*;

/**
 * Comprehensive test suite for the Router class.
 *
 * Tests cover:
 * - Route registration and discovery
 * - Authentication and authorization filters
 * - Error handling and exception management
 * - API vs web endpoint handling
 * - Template rendering and JSON responses
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RouterTest {

    @Nested
    @DisplayName("Router Initialization Tests")
    class RouterInitializationTests {

        @Test
        @DisplayName("Should create Router with all required dependencies")
        void testRouterCreationWithDependencies() {
            // Arrange
            GsonResponseTransformer gsonResponseTransformer = mock(GsonResponseTransformer.class);
            TemplateEngine templateEngine = mock(TemplateEngine.class);
            Localization localization = mock(Localization.class);
            Gson gson = new Gson();
            AppConfig appConfig = mock(AppConfig.class);
            UserService userService = mock(UserService.class);
            AuthenticationFilter authenticationFilter = mock(AuthenticationFilter.class);
            AnonymousAllowedFilter anonymousAllowedFilter = mock(AnonymousAllowedFilter.class);
            DenyAllFilter denyAllFilter = mock(DenyAllFilter.class);
            PermitAllFilter permitAllFilter = mock(PermitAllFilter.class);
            Map<Class<?>, Object> controllers = new HashMap<>();

            // Act & Assert
            assertDoesNotThrow(() -> {
                Router router = new Router(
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
                assertNotNull(router);
            });
        }

        @Test
        @DisplayName("Should throw NullPointerException when required dependency is null")
        void testRouterCreationWithNullDependencies() {
            // Arrange
            Map<Class<?>, Object> controllers = new HashMap<>();

            // Act & Assert
            assertThrows(NullPointerException.class, () -> {
                new Router(
                        null, // gsonResponseTransformer
                        mock(TemplateEngine.class),
                        mock(Localization.class),
                        new Gson(),
                        mock(AppConfig.class),
                        mock(UserService.class),
                        mock(AuthenticationFilter.class),
                        mock(AnonymousAllowedFilter.class),
                        mock(DenyAllFilter.class),
                        mock(PermitAllFilter.class),
                        controllers);
            });
        }
    }

    @Nested
    @DisplayName("Route Model Creation Tests")
    class RouteModelCreationTests {

        private Router router;
        private TemplateEngine templateEngine;
        private Localization localization;
        private Gson gson;
        private AppConfig appConfig;
        private UserService userService;
        private Map<Class<?>, Object> controllers;

        @BeforeEach
        void setUp() {
            templateEngine = mock(TemplateEngine.class);
            localization = mock(Localization.class);
            gson = new Gson();
            appConfig = mock(AppConfig.class);
            userService = mock(UserService.class);
            controllers = new HashMap<>();

            router = spy(new Router(
                    mock(GsonResponseTransformer.class),
                    templateEngine,
                    localization,
                    gson,
                    appConfig,
                    userService,
                    mock(AuthenticationFilter.class),
                    mock(AnonymousAllowedFilter.class),
                    mock(DenyAllFilter.class),
                    mock(PermitAllFilter.class),
                    controllers));
        }

        @Test
        @DisplayName("Should create RouteModel for @Endpoint annotated methods")
        void testCreateRouteModelWithEndpoint() throws Exception {
            // Arrange
            TestWebController controller = new TestWebController();
            controllers.put(TestWebController.class, controller);
            java.lang.reflect.Method method =
                    TestWebController.class.getDeclaredMethod("testEndpoint", Request.class, Response.class);

            // Act
            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());

            // Assert
            assertNotNull(routeModel);
            assertEquals("/test", routeModel.getPath());
            assertEquals(HTTPMethod.GET, routeModel.getMethod());
            assertTrue(routeModel.isRequireAuthentication());
            assertFalse(routeModel.isAPI());
        }

        @Test
        @DisplayName("Should create RouteModel for @APIEndpoint annotated methods")
        void testCreateRouteModelWithAPIEndpoint() throws Exception {
            // Arrange
            TestAPIController controller = new TestAPIController();
            controllers.put(TestAPIController.class, controller);
            java.lang.reflect.Method method =
                    TestAPIController.class.getDeclaredMethod("testAPIEndpoint", Request.class, Response.class);

            // Act
            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());

            // Assert
            assertNotNull(routeModel);
            assertEquals("/api/test", routeModel.getPath());
            assertEquals(HTTPMethod.POST, routeModel.getMethod());
            assertTrue(routeModel.isRequireAuthentication());
            assertTrue(routeModel.isAPI());
        }

        @Test
        @DisplayName("Should return null for methods without @Endpoint or @APIEndpoint")
        void testCreateRouteModelWithoutAnnotation() throws Exception {
            // Arrange
            TestWebController controller = new TestWebController();
            controllers.put(TestWebController.class, controller);
            java.lang.reflect.Method method =
                    TestWebController.class.getDeclaredMethod("noAnnotationMethod", Request.class, Response.class);

            // Act
            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());

            // Assert
            assertNull(routeModel);
        }

        @ParameterizedTest
        @EnumSource(HTTPMethod.class)
        @DisplayName("Should create RouteModel with different HTTP methods")
        void testCreateRouteModelWithDifferentMethods(HTTPMethod method) throws Exception {
            // Arrange
            TestMultiMethodController controller = new TestMultiMethodController();
            controllers.put(TestMultiMethodController.class, controller);
            java.lang.reflect.Method targetMethod = Arrays.stream(TestMultiMethodController.class.getDeclaredMethods())
                    .filter(m -> m.isAnnotationPresent(Endpoint.class))
                    .filter(m -> m.getAnnotation(Endpoint.class).method().equals(method))
                    .findFirst()
                    .orElse(null);

            if (targetMethod != null) {
                // Act
                Router.RouteModel routeModel = router.createRouteModel(targetMethod, controller, new ArrayList<>());

                // Assert
                assertNotNull(routeModel);
                assertEquals(method, routeModel.getMethod());
            }
        }

        @Test
        @DisplayName("Should handle authorization filters on methods")
        void testCreateRouteModelWithMethodAuthorization() throws Exception {
            // Arrange
            TestAuthorizationController controller = new TestAuthorizationController();
            controllers.put(TestAuthorizationController.class, controller);
            java.lang.reflect.Method method = TestAuthorizationController.class.getDeclaredMethod(
                    "adminOnlyEndpoint", Request.class, Response.class);

            // Act
            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());

            // Assert
            assertNotNull(routeModel);
            assertFalse(routeModel.getRoleFilters().isEmpty());
            assertTrue(routeModel.getRoleFilters().stream().anyMatch(filter -> filter instanceof RolesAllowedFilter));
        }
    }

    @Nested
    @DisplayName("Authorization Filter Tests")
    class AuthorizationFilterTests {

        private Router router;
        private UserService userService;
        private Map<Class<?>, Object> controllers;

        @BeforeEach
        void setUp() {
            userService = mock(UserService.class);
            controllers = new HashMap<>();

            router = spy(new Router(
                    mock(GsonResponseTransformer.class),
                    mock(TemplateEngine.class),
                    mock(Localization.class),
                    new Gson(),
                    mock(AppConfig.class),
                    userService,
                    mock(AuthenticationFilter.class),
                    mock(AnonymousAllowedFilter.class),
                    mock(DenyAllFilter.class),
                    mock(PermitAllFilter.class),
                    controllers));
        }

        @Test
        @DisplayName("Should extract @DenyAll authorization filter")
        void testGetAuthorizationFiltersWithDenyAll() throws Exception {
            // Arrange
            TestAuthorizationController controller = new TestAuthorizationController();
            java.lang.reflect.Method method = TestAuthorizationController.class.getDeclaredMethod(
                    "denyAllEndpoint", Request.class, Response.class);

            // Act
            List<Filter> filters = router.getAuthorizationFilters(method);

            // Assert
            assertEquals(1, filters.size());
            assertTrue(filters.get(0) instanceof DenyAllFilter);
        }

        @Test
        @DisplayName("Should extract @PermitAll authorization filter")
        void testGetAuthorizationFiltersWithPermitAll() throws Exception {
            // Arrange
            TestAuthorizationController controller = new TestAuthorizationController();
            java.lang.reflect.Method method = TestAuthorizationController.class.getDeclaredMethod(
                    "permitAllEndpoint", Request.class, Response.class);

            // Act
            List<Filter> filters = router.getAuthorizationFilters(method);

            // Assert
            assertEquals(1, filters.size());
            assertTrue(filters.get(0) instanceof PermitAllFilter);
        }

        @Test
        @DisplayName("Should extract @AnonymousAllowed authorization filter")
        void testGetAuthorizationFiltersWithAnonymousAllowed() throws Exception {
            // Arrange
            TestAuthorizationController controller = new TestAuthorizationController();
            java.lang.reflect.Method method = TestAuthorizationController.class.getDeclaredMethod(
                    "anonymousAllowedEndpoint", Request.class, Response.class);

            // Act
            List<Filter> filters = router.getAuthorizationFilters(method);

            // Assert
            assertEquals(1, filters.size());
            assertTrue(filters.get(0) instanceof AnonymousAllowedFilter);
        }

        @Test
        @DisplayName("Should extract @RolesAllowed authorization filter")
        void testGetAuthorizationFiltersWithRolesAllowed() throws Exception {
            // Arrange
            TestAuthorizationController controller = new TestAuthorizationController();
            java.lang.reflect.Method method = TestAuthorizationController.class.getDeclaredMethod(
                    "rolesAllowedEndpoint", Request.class, Response.class);

            // Act
            List<Filter> filters = router.getAuthorizationFilters(method);

            // Assert
            assertEquals(1, filters.size());
            assertTrue(filters.get(0) instanceof RolesAllowedFilter);
            RolesAllowedFilter rolesFilter = (RolesAllowedFilter) filters.get(0);
            // Note: RolesAllowedFilter doesn't expose the roles directly, but we can verify it's the right type
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        private Router router;
        private Localization localization;
        private TemplateEngine templateEngine;
        private Gson gson;

        @BeforeEach
        void setUp() {
            localization = mock(Localization.class);
            templateEngine = mock(TemplateEngine.class);
            gson = new Gson();

            when(localization.getString(any(), any())).thenReturn("Mocked Error Message");
            when(templateEngine.render(any())).thenReturn("Mocked Error Template");

            router = spy(new Router(
                    mock(GsonResponseTransformer.class),
                    templateEngine,
                    localization,
                    gson,
                    mock(AppConfig.class),
                    mock(UserService.class),
                    mock(AuthenticationFilter.class),
                    mock(AnonymousAllowedFilter.class),
                    mock(DenyAllFilter.class),
                    mock(PermitAllFilter.class),
                    new HashMap<>()));
        }

        @Test
        @DisplayName("Should detect JSON requests correctly")
        void testIsRequestJson() {
            // Arrange
            Request jsonRequest = mock(Request.class);
            when(jsonRequest.contentType()).thenReturn("application/json");

            Request htmlRequest = mock(Request.class);
            when(htmlRequest.contentType()).thenReturn("text/html");

            Request nullRequest = mock(Request.class);
            when(nullRequest.contentType()).thenReturn(null);

            // Act & Assert
            assertTrue(router.isRequestJson(jsonRequest));
            assertFalse(router.isRequestJson(htmlRequest));
            assertFalse(router.isRequestJson(nullRequest));
        }

        @Test
        @DisplayName("Should generate JSON error responses")
        void testGenerateJsonError() {
            // Arrange
            Router.Error error = Router.Error.RESOURCE_NOT_FOUND;
            String locale = "en-US";

            // Act
            String jsonError = router.generateJsonError(error);

            // Assert
            assertNotNull(jsonError);
            assertTrue(jsonError.contains("\"success\":false"));
            assertTrue(jsonError.contains("error.resource_not_found"));
        }

        @Test
        @DisplayName("Should serve HTML error templates")
        void testServeError() {
            // Arrange
            Router.Error error = Router.Error.ACCESS_DENIED;
            String locale = "en-US";

            // Act
            String errorHtml = router.serveError(error);

            // Assert
            assertNotNull(errorHtml);
            assertEquals("Mocked Error Template", errorHtml);
        }

        @Test
        @DisplayName("Should handle LoginRequired exceptions")
        void testHandleLoginRequired() throws Exception {
            // Arrange
            Request request = mock(Request.class);
            when(request.cookie("lang")).thenReturn("en-US");
            Response response = mock(Response.class);

            LoginRequired exception = new LoginRequired();

            // Act
            router.handleLoginRequired(exception, request, response);

            // Assert
            verify(response).status(401);
            verify(response).type("application/json");
        }

        @Test
        @DisplayName("Should handle AccessDenied exceptions")
        void testHandleAccessDenied() throws Exception {
            // Arrange
            Request request = mock(Request.class);
            when(request.cookie("lang")).thenReturn("en-US");
            Response response = mock(Response.class);

            AccessDenied exception = new AccessDenied();

            // Act
            router.handleAccessDenied(exception, request, response);

            // Assert
            verify(response).status(403);
        }

        @Test
        @DisplayName("Should handle AccountDisabled exceptions")
        void testHandleAccountDisabled() throws Exception {
            // Arrange
            Request request = mock(Request.class);
            when(request.cookie("lang")).thenReturn("en-US");
            Response response = mock(Response.class);

            AccountDisabled exception = new AccountDisabled();

            // Act
            router.handleAccountDisabled(exception, request, response);

            // Assert
            verify(response).status(403);
        }

        @Test
        @DisplayName("Should handle SQLException")
        void testHandleSQLException() throws Exception {
            // Arrange
            Request request = mock(Request.class);
            when(request.cookie("lang")).thenReturn("en-US");
            Response response = mock(Response.class);

            SQLException exception = new SQLException("Test SQL error");

            // Act
            router.handleSQLException(exception, request, response);

            // Assert
            verify(response).status(500);
        }

        @Test
        @DisplayName("Should handle JsonParseException")
        void testHandleJsonParseException() throws Exception {
            // Arrange
            Request request = mock(Request.class);
            when(request.cookie("lang")).thenReturn("en-US");
            when(request.contentType()).thenReturn("application/json");
            Response response = mock(Response.class);

            JsonParseException exception = new JsonParseException("Invalid JSON");

            // Act
            router.handleJsonParseException(exception, request, response);

            // Assert
            verify(response).status(400);
            verify(response).type("application/json");
        }
    }

    @Nested
    @DisplayName("Route Registration Integration Tests")
    class RouteRegistrationIntegrationTests {

        private Router router;
        private Map<Class<?>, Object> controllers;

        @BeforeEach
        void setUp() {
            controllers = new HashMap<>();

            router = spy(new Router(
                    mock(GsonResponseTransformer.class),
                    mock(TemplateEngine.class),
                    mock(Localization.class),
                    new Gson(),
                    mock(AppConfig.class),
                    mock(UserService.class),
                    mock(AuthenticationFilter.class),
                    mock(AnonymousAllowedFilter.class),
                    mock(DenyAllFilter.class),
                    mock(PermitAllFilter.class),
                    controllers));
        }

        @Test
        @DisplayName("Should discover all routes from multiple controllers")
        void testCreateRouteModelsFromMultipleControllers() throws Exception {
            // Arrange
            controllers.put(TestWebController.class, new TestWebController());
            controllers.put(TestAPIController.class, new TestAPIController());
            controllers.put(TestAuthorizationController.class, new TestAuthorizationController());

            // Act
            List<Router.RouteModel> routeModels =
                    router.createRouteModels(TestWebController.class, new TestWebController());

            // Assert
            assertFalse(routeModels.isEmpty());
            assertTrue(routeModels.size() >= 1); // At least the testEndpoint should be discovered

            // Verify we found the test endpoint
            boolean foundTestEndpoint = routeModels.stream()
                    .anyMatch(route -> "/test".equals(route.getPath()) && HTTPMethod.GET.equals(route.getMethod()));
            assertTrue(foundTestEndpoint, "Should have found the /test GET endpoint");
        }

        @Test
        @DisplayName("Should handle controller with mixed endpoint types")
        void testControllerWithMixedEndpoints() throws Exception {
            // Arrange
            MixedEndpointController controller = new MixedEndpointController();
            controllers.put(MixedEndpointController.class, controller);

            // Act
            List<Router.RouteModel> routeModels = router.createRouteModels(MixedEndpointController.class, controller);

            // Assert
            assertFalse(routeModels.isEmpty());

            // Verify API endpoint
            boolean foundApiEndpoint = routeModels.stream()
                    .anyMatch(route -> "/api/data".equals(route.getPath())
                            && HTTPMethod.GET.equals(route.getMethod())
                            && route.isAPI());
            assertTrue(foundApiEndpoint, "Should have found the /api/data GET API endpoint");

            // Verify web endpoint
            boolean foundWebEndpoint = routeModels.stream()
                    .anyMatch(route -> "/web/page".equals(route.getPath())
                            && HTTPMethod.POST.equals(route.getMethod())
                            && !route.isAPI());
            assertTrue(foundWebEndpoint, "Should have found the /web/page POST web endpoint");
        }

        @Test
        @DisplayName("Should handle endpoints with different authentication requirements")
        void testEndpointsWithDifferentAuthRequirements() throws Exception {
            // Arrange
            AuthRequirementController controller = new AuthRequirementController();
            controllers.put(AuthRequirementController.class, controller);

            // Act
            List<Router.RouteModel> routeModels = router.createRouteModels(AuthRequirementController.class, controller);

            // Assert
            assertFalse(routeModels.isEmpty());

            // Find endpoints with different auth requirements
            Optional<Router.RouteModel> authRequired = routeModels.stream()
                    .filter(route -> "/secure".equals(route.getPath()))
                    .findFirst();

            Optional<Router.RouteModel> noAuthRequired = routeModels.stream()
                    .filter(route -> "/public".equals(route.getPath()))
                    .findFirst();

            assertTrue(authRequired.isPresent(), "Should find /secure endpoint");
            assertTrue(noAuthRequired.isPresent(), "Should find /public endpoint");

            assertTrue(authRequired.get().isRequireAuthentication(), "/secure should require authentication");
            assertFalse(noAuthRequired.get().isRequireAuthentication(), "/public should not require authentication");
        }
    }

    @Nested
    @DisplayName("Router Integration Tests")
    class RouterIntegrationTests {

        private Router router;
        private Map<Class<?>, Object> controllers;

        @BeforeEach
        void setUp() {
            controllers = new HashMap<>();

            router = spy(new Router(
                    mock(GsonResponseTransformer.class),
                    mock(TemplateEngine.class),
                    mock(Localization.class),
                    new Gson(),
                    mock(AppConfig.class),
                    mock(UserService.class),
                    mock(AuthenticationFilter.class),
                    mock(AnonymousAllowedFilter.class),
                    mock(DenyAllFilter.class),
                    mock(PermitAllFilter.class),
                    controllers));
        }

        @Test
        @DisplayName("Should register complete route configurations")
        void testCompleteRouteRegistration() throws Exception {
            // Arrange - Register multiple controllers
            controllers.put(TestWebController.class, new TestWebController());
            controllers.put(TestAPIController.class, new TestAPIController());
            controllers.put(TestAuthorizationController.class, new TestAuthorizationController());
            controllers.put(MixedEndpointController.class, new MixedEndpointController());
            controllers.put(AuthRequirementController.class, new AuthRequirementController());

            // Act - Create route models for all controllers
            List<Router.RouteModel> allRouteModels = new ArrayList<>();
            for (Map.Entry<Class<?>, Object> entry : controllers.entrySet()) {
                List<Router.RouteModel> routeModels = router.createRouteModels(entry.getKey(), entry.getValue());
                allRouteModels.addAll(routeModels);
            }

            // Assert
            assertFalse(allRouteModels.isEmpty(), "Should discover routes from all controllers");

            // Verify different types of endpoints are discovered
            assertTrue(allRouteModels.stream().anyMatch(route -> !route.isAPI()), "Should have web endpoints");
            assertTrue(allRouteModels.stream().anyMatch(route -> route.isAPI()), "Should have API endpoints");

            // Verify different HTTP methods are supported
            Set<HTTPMethod> methods = allRouteModels.stream()
                    .map(Router.RouteModel::getMethod)
                    .collect(java.util.stream.Collectors.toSet());
            assertTrue(methods.contains(HTTPMethod.GET), "Should support GET requests");
            assertTrue(methods.contains(HTTPMethod.POST), "Should support POST requests");

            // Verify authentication requirements are varied
            assertTrue(
                    allRouteModels.stream().anyMatch(Router.RouteModel::isRequireAuthentication),
                    "Should have endpoints requiring authentication");
            assertTrue(
                    allRouteModels.stream().anyMatch(route -> !route.isRequireAuthentication()),
                    "Should have endpoints not requiring authentication");
        }

        @Test
        @DisplayName("Should handle route model execution")
        void testRouteModelExecution() throws Exception {
            // Arrange
            TestWebController controller = new TestWebController();
            controllers.put(TestWebController.class, controller);
            java.lang.reflect.Method method =
                    TestWebController.class.getDeclaredMethod("testEndpoint", Request.class, Response.class);

            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());
            assertNotNull(routeModel);

            Request request = mock(Request.class);
            Response response = mock(Response.class);

            // Act
            ModelAndView result = routeModel.handle(request, response);

            // Assert
            assertNotNull(result);
            assertEquals("test", result.getViewName());
        }

        @Test
        @DisplayName("Should handle API route model execution")
        void testAPIRouteModelExecution() throws Exception {
            // Arrange
            TestAPIController controller = new TestAPIController();
            controllers.put(TestAPIController.class, controller);
            java.lang.reflect.Method method =
                    TestAPIController.class.getDeclaredMethod("testAPIEndpoint", Request.class, Response.class);

            Router.RouteModel routeModel = router.createRouteModel(method, controller, new ArrayList<>());
            assertNotNull(routeModel);

            Request request = mock(Request.class);
            Response response = mock(Response.class);

            // Act
            ResultDTO<String> result = routeModel.handleAPI(request, response);

            // Assert
            assertNotNull(result);
            assertTrue(result.isSuccess());
            assertEquals("API response", result.getData());
        }
    }

    // Test Controller Classes

    @Controller
    static class TestWebController {
        @Endpoint(method = HTTPMethod.GET, path = "/test", authentication = true)
        public ModelAndView testEndpoint(Request request, Response response) {
            Map<String, Object> model = new HashMap<>();
            return new ModelAndView(model, "test");
        }

        public ModelAndView noAnnotationMethod(Request request, Response response) {
            Map<String, Object> model = new HashMap<>();
            return new ModelAndView(model, "noannotation");
        }
    }

    @Controller
    static class TestAPIController {
        @APIEndpoint(method = HTTPMethod.POST, path = "/api/test", authentication = true)
        public ResultDTO<String> testAPIEndpoint(Request request, Response response) {
            return AbstractController.success("API response");
        }
    }

    @Controller
    static class TestMultiMethodController {
        @Endpoint(method = HTTPMethod.GET, path = "/get", authentication = true)
        public ModelAndView getEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "get");
        }

        @Endpoint(method = HTTPMethod.POST, path = "/post", authentication = true)
        public ModelAndView postEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "post");
        }

        @Endpoint(method = HTTPMethod.PUT, path = "/put", authentication = true)
        public ModelAndView putEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "put");
        }

        @Endpoint(method = HTTPMethod.DELETE, path = "/delete", authentication = true)
        public ModelAndView deleteEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "delete");
        }

        @Endpoint(method = HTTPMethod.OPTIONS, path = "/options", authentication = true)
        public ModelAndView optionsEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "options");
        }
    }

    @Controller
    static class TestAuthorizationController {
        @Endpoint(method = HTTPMethod.GET, path = "/admin")
        @DenyAll
        public ModelAndView denyAllEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "admin");
        }

        @Endpoint(method = HTTPMethod.GET, path = "/public")
        @PermitAll
        public ModelAndView permitAllEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "public");
        }

        @Endpoint(method = HTTPMethod.GET, path = "/anonymous")
        @AnonymousAllowed
        public ModelAndView anonymousAllowedEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "anonymous");
        }

        @Endpoint(method = HTTPMethod.GET, path = "/roles")
        @RolesAllowed({AuthorizationRole.ROLE_ADMIN, AuthorizationRole.ROLE_USER})
        public ModelAndView rolesAllowedEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "roles");
        }

        @Endpoint(method = HTTPMethod.GET, path = "/admin-only")
        public ModelAndView adminOnlyEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "admin-only");
        }
    }

    @Controller
    static class MixedEndpointController {
        @APIEndpoint(method = HTTPMethod.GET, path = "/api/data", authentication = true)
        public ResultDTO<Map<String, String>> apiDataEndpoint(Request request, Response response) {
            Map<String, String> data = new HashMap<>();
            data.put("key", "value");
            return AbstractController.success(data);
        }

        @Endpoint(method = HTTPMethod.POST, path = "/web/page", authentication = false)
        public ModelAndView webPageEndpoint(Request request, Response response) {
            Map<String, Object> model = new HashMap<>();
            model.put("message", "Hello Web");
            return new ModelAndView(model, "webpage");
        }

        @Endpoint(method = HTTPMethod.PUT, path = "/web/update", authentication = true)
        public ModelAndView webUpdateEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "update");
        }
    }

    @Controller
    static class AuthRequirementController {
        @Endpoint(method = HTTPMethod.GET, path = "/secure", authentication = true)
        public ModelAndView secureEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "secure");
        }

        @Endpoint(method = HTTPMethod.GET, path = "/public", authentication = false)
        public ModelAndView publicEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "public");
        }

        @Endpoint(method = HTTPMethod.POST, path = "/login", authentication = false)
        public ModelAndView loginEndpoint(Request request, Response response) {
            return new ModelAndView(new HashMap<>(), "login");
        }
    }
}
