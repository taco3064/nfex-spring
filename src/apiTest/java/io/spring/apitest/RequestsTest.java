package io.spring.apitest;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.instanceOf;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

class RequestsTest extends ApiTestBase {

  @Test
  void aBodyWithoutTheRootKeyAnswers400() {
    String id = unique();
    anonymous()
        .body(map("email", "x" + id + "@example.com", "username", "x" + id, "password", "pw"))
        .post("/users")
        .then()
        .statusCode(400);
    anonymous()
        .body(map("article", map("email", "x" + id + "@example.com")))
        .post("/users")
        .then()
        .statusCode(400);
  }

  @Test
  void malformedJsonAnswers400() {
    anonymous().body("{\"user\": {\"email\": ").post("/users").then().statusCode(400);
    anonymous().body("not json at all").post("/users").then().statusCode(400);
  }

  @Test
  void aMissingRootKeyOnAnArticleAnswers400() {
    Account author = register();
    as(author)
        .body(map("title", "t", "description", "d", "body", "b"))
        .post("/articles")
        .then()
        .statusCode(400);
  }

  @Test
  void aBlankEmailAnswers422WithAListOfMessages() {
    String id = unique();
    anonymous()
        .body(map("user", map("email", "", "username", "b" + id, "password", "pw")))
        .post("/users")
        .then()
        .statusCode(422)
        .body("errors.email", instanceOf(java.util.List.class))
        .body("errors.email", hasItem("can't be empty"));
  }

  @Test
  void aBlankArticleTitleAnswers422WithAListOfMessages() {
    Account author = register();
    as(author)
        .body(map("article", map("title", "", "description", "d", "body", "b")))
        .post("/articles")
        .then()
        .statusCode(422)
        .contentType(ContentType.JSON)
        .body("errors.title", instanceOf(java.util.List.class));
  }
}
