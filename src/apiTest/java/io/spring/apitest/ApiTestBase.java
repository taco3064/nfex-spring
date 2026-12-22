package io.spring.apitest;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base class of the HTTP tests. It points rest-assured at the running application and offers
 * helpers that create uniquely named users and articles, so no test depends on data left behind by
 * another test or an earlier run.
 */
abstract class ApiTestBase {
  static final String ISO_TIME = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z$";
  static final JsonMapper JSON = JsonMapper.builder().build();

  @BeforeAll
  static void pointAtApplication() {
    String base = System.getenv("API_BASE_URL");
    if (base == null || base.trim().isEmpty()) {
      throw new IllegalStateException(
          "API_BASE_URL must point at the running application, for example"
              + " API_BASE_URL=http://localhost:8080");
    }
    RestAssured.baseURI = base.trim().replaceAll("/+$", "");
    RestAssured.port = -1;
  }

  /** A registered user. */
  static final class Account {
    final String email;
    final String username;
    final String password;
    final String token;

    Account(String email, String username, String password, String token) {
      this.email = email;
      this.username = username;
      this.password = password;
      this.token = token;
    }
  }

  static String unique() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
  }

  static Map<String, Object> map(Object... keyValues) {
    Map<String, Object> result = new LinkedHashMap<>();
    for (int i = 0; i < keyValues.length; i += 2) {
      result.put((String) keyValues[i], keyValues[i + 1]);
    }
    return result;
  }

  static RequestSpecification anonymous() {
    return given().contentType(ContentType.JSON);
  }

  static RequestSpecification as(String token) {
    return given().contentType(ContentType.JSON).header("Authorization", "Token " + token);
  }

  static RequestSpecification as(Account account) {
    return as(account.token);
  }

  static Response registerRaw(String email, String username, String password) {
    return anonymous()
        .body(map("user", map("email", email, "username", username, "password", password)))
        .post("/users");
  }

  /** Registers a user with a fresh email and username. */
  static Account register() {
    String id = unique();
    String email = "u" + id + "@example.com";
    String username = "u" + id;
    String password = "pw-" + id;
    String token =
        registerRaw(email, username, password)
            .then()
            .statusCode(201)
            .body("user.token", notNullValue())
            .extract()
            .path("user.token");
    return new Account(email, username, password, token);
  }

  /** Creates an article with a fresh title; returns its slug. */
  static String createArticle(Account author, String... tags) {
    return createArticleWithTitle(author, "Title " + unique(), tags);
  }

  static String createArticleWithTitle(Account author, String title, String... tags) {
    List<String> tagList = new ArrayList<>(List.of(tags));
    return as(author)
        .body(
            map(
                "article",
                map(
                    "title",
                    title,
                    "description",
                    "description of " + title,
                    "body",
                    "body of " + title,
                    "tagList",
                    tagList)))
        .post("/articles")
        .then()
        .statusCode(200)
        .extract()
        .path("article.slug");
  }

  static String addComment(Account author, String slug, String body) {
    return as(author)
        .body(map("comment", map("body", body)))
        .post("/articles/" + slug + "/comments")
        .then()
        .statusCode(201)
        .extract()
        .path("comment.id");
  }

  /** Sends a GraphQL request; the token may be null. */
  static Response graphql(String token, String query, Map<String, Object> variables) {
    RequestSpecification spec = token == null ? anonymous() : as(token);
    return spec.body(map("query", query, "variables", variables == null ? map() : variables))
        .post("/graphql");
  }

  /** Waits so that two articles written one after the other get different creation times. */
  static void tick() {
    try {
      Thread.sleep(15);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
