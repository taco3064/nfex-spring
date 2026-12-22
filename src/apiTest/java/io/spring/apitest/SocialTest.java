package io.spring.apitest;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;

class SocialTest extends ApiTestBase {

  @Test
  void commentsAreAddedListedAndDeleted() {
    Account author = register();
    Account commenter = register();
    String slug = createArticle(author);
    String body = "comment " + unique();

    String id =
        as(commenter)
            .body(map("comment", map("body", body)))
            .post("/articles/" + slug + "/comments")
            .then()
            .statusCode(201)
            .body("comment.body", equalTo(body))
            .body("comment.author.username", equalTo(commenter.username))
            .extract()
            .path("comment.id");

    anonymous()
        .get("/articles/" + slug + "/comments")
        .then()
        .statusCode(200)
        .body("comments", hasSize(1))
        .body("comments[0].id", equalTo(id))
        .body("comments[0].body", equalTo(body));

    as(commenter).delete("/articles/" + slug + "/comments/" + id).then().statusCode(204);
    anonymous().get("/articles/" + slug + "/comments").then().body("comments", hasSize(0));
  }

  @Test
  void theArticleAuthorMayDeleteAnotherUsersComment() {
    Account author = register();
    Account commenter = register();
    String slug = createArticle(author);
    String id = addComment(commenter, slug, "hello");
    as(author).delete("/articles/" + slug + "/comments/" + id).then().statusCode(204);
  }

  @Test
  void profilesAreReadableAndFollowsToggle() {
    Account user = register();
    Account target = register();

    anonymous()
        .get("/profiles/" + target.username)
        .then()
        .statusCode(200)
        .body("profile.username", equalTo(target.username))
        .body("profile.following", equalTo(false));

    as(user)
        .post("/profiles/" + target.username + "/follow")
        .then()
        .statusCode(200)
        .body("profile.following", equalTo(true));
    as(user).get("/profiles/" + target.username).then().body("profile.following", equalTo(true));
    as(user)
        .delete("/profiles/" + target.username + "/follow")
        .then()
        .statusCode(200)
        .body("profile.following", equalTo(false));
    as(user).get("/profiles/" + target.username).then().body("profile.following", equalTo(false));
  }

  @Test
  void aNonAuthorGets403OnArticleAndCommentChanges() {
    Account author = register();
    Account other = register();
    String slug = createArticle(author);
    String id = addComment(author, slug, "mine");

    as(other)
        .body(map("article", map("title", "stolen " + unique())))
        .put("/articles/" + slug)
        .then()
        .statusCode(403);
    as(other).delete("/articles/" + slug).then().statusCode(403);
    as(other).delete("/articles/" + slug + "/comments/" + id).then().statusCode(403);

    anonymous().get("/articles/" + slug).then().statusCode(200);
    anonymous().get("/articles/" + slug + "/comments").then().body("comments.id", hasItem(id));
  }

  @Test
  void requestsWithoutATokenAnswer401() {
    Account author = register();
    String slug = createArticle(author);
    anonymous()
        .body(map("article", map("title", "t", "description", "d", "body", "b")))
        .post("/articles")
        .then()
        .statusCode(401);
    anonymous().get("/user").then().statusCode(401);
    anonymous().get("/articles/feed").then().statusCode(401);
    anonymous().post("/articles/" + slug + "/favorite").then().statusCode(401);
    anonymous().post("/profiles/" + author.username + "/follow").then().statusCode(401);
    anonymous()
        .body(map("comment", map("body", "x")))
        .post("/articles/" + slug + "/comments")
        .then()
        .statusCode(401);
    anonymous().delete("/articles/" + slug).then().statusCode(401);
  }

  @Test
  void readingNeedsNoSignIn() {
    Account author = register();
    String slug = createArticle(author);
    anonymous().get("/articles").then().statusCode(200);
    anonymous().get("/articles/" + slug).then().statusCode(200);
    anonymous().get("/articles/" + slug + "/comments").then().statusCode(200);
    anonymous().get("/profiles/" + author.username).then().statusCode(200);
    anonymous().get("/tags").then().statusCode(200);
  }

  @Test
  void whatDoesNotExistAnswers404WithAJsonBody() {
    String missing = "missing-" + unique();
    for (String path :
        new String[] {
          "/articles/" + missing, "/articles/" + missing + "/comments", "/profiles/" + missing
        }) {
      anonymous()
          .get(path)
          .then()
          .statusCode(404)
          .contentType(io.restassured.http.ContentType.JSON)
          .body("$", not(equalTo(null)));
      Object body = anonymous().get(path).then().extract().jsonPath().get("$");
      org.junit.jupiter.api.Assertions.assertTrue(
          body instanceof java.util.Map, "404 body of " + path + " should be a JSON object");
    }
  }
}
