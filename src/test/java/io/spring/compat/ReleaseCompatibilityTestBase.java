package io.spring.compat;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Starts the whole application on a SQLite file rebuilt from {@code compat/release-db.sql}, an
 * image of a database written by an earlier release. Subclasses only read, so they share one
 * application context. Expected values are written out as literals on purpose: they must not follow
 * the code under test.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ReleaseCompatibilityTestBase {

  static final String ALICE_ID = "b14a008a-f6f9-4222-a153-1961d6375364";
  static final String BOB_ID = "99f5224a-13df-4d91-a2ba-0b4198316b93";
  static final String CAROL_ID = "21259df0-b583-4cd3-9545-a8ae53f49187";

  // Epoch milliseconds stored in articles.created_at; first and second are 59 ms apart.
  static final long FIRST_MS = 1797950011508L;
  static final long SECOND_MS = 1797950011567L;
  static final long THIRD_MS = 1797950012017L;
  static final long FOURTH_MS = 1797950012599L;

  static final String FIRST_ISO = "2026-12-22T14:33:31.508Z";
  static final String SECOND_ISO = "2026-12-22T14:33:31.567Z";
  static final String THIRD_ISO = "2026-12-22T14:33:32.017Z";
  static final String FOURTH_ISO = "2026-12-22T14:33:32.599Z";

  // Comments on second-post, oldest first.
  static final String[] COMMENT_IDS = {
    "826d31ee-9423-4645-bcbd-942599ec2930",
    "7ba3843a-0d76-45d9-b4ca-a80a1b07bccc",
    "42026ada-30d8-4f86-a318-49046aaa275f",
    "1a5d3132-1254-4d68-85d7-31054ddbd713"
  };
  static final long[] COMMENT_MS = {1797950014411L, 1797950014465L, 1797950014556L, 1797950014611L};
  static final String[] COMMENT_ISO = {
    "2026-12-22T14:33:34.411Z",
    "2026-12-22T14:33:34.465Z",
    "2026-12-22T14:33:34.556Z",
    "2026-12-22T14:33:34.611Z"
  };

  @Autowired MockMvc mvc;
  @Autowired Environment environment;

  @DynamicPropertySource
  static void databaseFromEarlierRelease(DynamicPropertyRegistry registry) throws Exception {
    Path dir = Paths.get(System.getProperty("user.dir"), "build", "compat");
    Files.createDirectories(dir);
    Path file = dir.resolve("release.db");
    Files.deleteIfExists(file);
    String sql =
        Files.readAllLines(
                Paths.get(
                    System.getProperty("user.dir"), "src/test/resources/compat/release-db.sql"),
                StandardCharsets.UTF_8)
            .stream()
            .filter(line -> !line.startsWith("--"))
            .collect(Collectors.joining("\n"));
    try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        Statement statement = connection.createStatement()) {
      for (String command : sql.split(";\\n")) {
        if (!command.trim().isEmpty()) {
          statement.execute(command);
        }
      }
    }
    registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + file);
  }

  MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
    return token == null ? request : request.header("Authorization", "Token " + token);
  }

  MockHttpServletRequestBuilder getAs(String token, String url, Object... vars) {
    return withToken(get(url, vars), token);
  }

  /** Logs in with an email and password and returns the token the application issues. */
  String loginToken(String name) throws Exception {
    String body =
        mvc.perform(login(name + "@example.test", "password-" + name))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return com.jayway.jsonpath.JsonPath.read(body, "$.user.token");
  }

  MockHttpServletRequestBuilder login(String email, String password) {
    return post("/users/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"user\":{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}}");
  }

  /** Runs a GraphQL query and returns the response body. */
  String graphql(String query) throws Exception {
    return mvc.perform(
            MockMvcRequestBuilders.post("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"query\":\"" + query.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}"))
        .andReturn()
        .getResponse()
        .getContentAsString();
  }
}
