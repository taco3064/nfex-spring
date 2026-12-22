package io.spring.apitest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

/** Time format, CORS, and the absence of a session. */
class HttpBehaviourTest extends ApiTestBase {

  @Test
  void restTimesAreUtcIsoWithMilliseconds() {
    Account author = register();
    String slug = createArticle(author);
    String id = addComment(author, slug, "hi");

    anonymous()
        .get("/articles/" + slug)
        .then()
        .body("article.createdAt", matchesPattern(ISO_TIME))
        .body("article.updatedAt", matchesPattern(ISO_TIME));
    anonymous()
        .get("/articles/" + slug + "/comments")
        .then()
        .body("comments[0].id", equalTo(id))
        .body("comments[0].createdAt", matchesPattern(ISO_TIME))
        .body("comments[0].updatedAt", matchesPattern(ISO_TIME));
    anonymous()
        .queryParam("author", author.username)
        .get("/articles")
        .then()
        .body("articles[0].createdAt", matchesPattern(ISO_TIME))
        .body("articles[0].updatedAt", matchesPattern(ISO_TIME));
  }

  @Test
  void anyOriginIsAllowedWithoutCredentials() {
    Response response =
        anonymous().header("Origin", "https://" + unique() + ".example.org").get("/tags");
    response.then().statusCode(200).header("Access-Control-Allow-Origin", "*");
    org.junit.jupiter.api.Assertions.assertNotEquals(
        "true", response.getHeader("Access-Control-Allow-Credentials"));
  }

  @Test
  void aPreflightIsAnswered() {
    String origin = "https://" + unique() + ".example.org";
    Response response =
        anonymous()
            .header("Origin", origin)
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "Authorization, Content-Type")
            .options("/articles");
    response.then().statusCode(200).header("Access-Control-Allow-Origin", "*");
    org.junit.jupiter.api.Assertions.assertNotEquals(
        "true", response.getHeader("Access-Control-Allow-Credentials"));
    String headers = String.valueOf(response.getHeader("Access-Control-Allow-Headers"));
    org.hamcrest.MatcherAssert.assertThat(headers.toLowerCase(), containsString("authorization"));
    org.hamcrest.MatcherAssert.assertThat(headers.toLowerCase(), containsString("content-type"));
  }

  private static void assertNoCookie(Response response) {
    org.junit.jupiter.api.Assertions.assertNull(
        response.getHeader("Set-Cookie"), "no session cookie may be set");
    org.junit.jupiter.api.Assertions.assertTrue(response.getDetailedCookies().size() == 0);
  }

  @Test
  void noSessionCookieIsSet() {
    String id = unique();
    Response registered = registerRaw("c" + id + "@example.com", "c" + id, "pw");
    registered.then().statusCode(201);
    assertNoCookie(registered);
    Account account = register();
    String slug = createArticle(account);

    Response login =
        anonymous()
            .body(map("user", map("email", account.email, "password", account.password)))
            .post("/users/login");
    login.then().statusCode(200);
    assertNoCookie(login);
    Response current = as(account).get("/user");
    current.then().statusCode(200);
    assertNoCookie(current);
    Response unauthorized = anonymous().get("/user");
    unauthorized.then().statusCode(401);
    assertNoCookie(unauthorized);
    Response missing = anonymous().get("/articles/missing-" + unique());
    missing.then().statusCode(404);
    assertNoCookie(missing);
    Response article = anonymous().get("/articles/" + slug);
    article.then().statusCode(200);
    assertNoCookie(article);
    Response graphql = graphql(account.token, "{ me { username } }", null);
    graphql.then().statusCode(200);
    assertNoCookie(graphql);
  }

  @Test
  void graphiqlIsServedWithoutSignIn() {
    anonymous()
        .get("/graphiql")
        .then()
        .statusCode(200)
        .header("Content-Type", containsString("text/html"))
        .body(not(equalTo("")));
  }
}
