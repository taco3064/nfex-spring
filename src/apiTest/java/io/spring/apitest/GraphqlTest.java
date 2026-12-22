package io.spring.apitest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import java.util.List;
import org.junit.jupiter.api.Test;

class GraphqlTest extends ApiTestBase {
  private static final String ARTICLES_PAGE =
      "query($first: Int, $after: String, $last: Int, $before: String, $author: String) {"
          + " articles(first: $first, after: $after, last: $last, before: $before,"
          + " authoredBy: $author) {"
          + " edges { cursor node { slug } }"
          + " pageInfo { hasNextPage hasPreviousPage startCursor endCursor } } }";

  @Test
  void createUserLoginAndMe() {
    String id = unique();
    String email = "g" + id + "@example.com";
    graphql(
            null,
            "mutation($input: CreateUserInput) { createUser(input: $input) {"
                + " __typename ... on UserPayload { user { email username token } } } }",
            map("input", map("email", email, "username", "g" + id, "password", "pw-" + id)))
        .then()
        .statusCode(200)
        .body("data.createUser.__typename", equalTo("UserPayload"))
        .body("data.createUser.user.email", equalTo(email))
        .body("data.createUser.user.username", equalTo("g" + id));

    String token =
        graphql(
                null,
                "mutation($e: String!, $p: String!) { login(email: $e, password: $p) {"
                    + " user { email token } } }",
                map("e", email, "p", "pw-" + id))
            .then()
            .statusCode(200)
            .body("data.login.user.email", equalTo(email))
            .extract()
            .path("data.login.user.token");

    graphql(token, "{ me { email username } }", null)
        .then()
        .statusCode(200)
        .body("data.me.email", equalTo(email))
        .body("data.me.username", equalTo("g" + id));
  }

  @Test
  void aWrongLoginAnswersUnauthenticated() {
    Account account = register();
    graphql(
            null,
            "mutation($e: String!, $p: String!) { login(email: $e, password: $p) {"
                + " user { email } } }",
            map("e", account.email, "p", "wrong-" + unique()))
        .then()
        .statusCode(200)
        .body("errors[0].extensions.errorType", equalTo("UNAUTHENTICATED"));
  }

  @Test
  void createUserWithInvalidFieldsAnswersTheErrorMember() {
    String query =
        "mutation($input: CreateUserInput) { createUser(input: $input) { __typename"
            + " ... on Error { message errors { key value } } } }";
    String id = unique();
    graphql(null, query, map("input", map("email", "", "username", "e" + id, "password", "pw")))
        .then()
        .statusCode(200)
        .body("data.createUser.__typename", equalTo("Error"))
        .body("data.createUser.message", equalTo("BAD_REQUEST"))
        .body("data.createUser.errors.key", hasItem("email"));

    Account existing = register();
    graphql(
            null,
            query,
            map(
                "input",
                map("email", existing.email, "username", "e" + unique(), "password", "pw")))
        .then()
        .statusCode(200)
        .body("data.createUser.__typename", equalTo("Error"))
        .body("data.createUser.errors.key", hasItem("email"));
  }

  @Test
  void articlesPageForwardWithFirstAndAfter() {
    Account author = register();
    String a = createArticle(author);
    tick();
    String b = createArticle(author);
    tick();
    String c = createArticle(author);

    Response page1 = graphql(null, ARTICLES_PAGE, map("first", 2, "author", author.username));
    page1
        .then()
        .statusCode(200)
        .body("data.articles.edges.node.slug", contains(c, b))
        .body("data.articles.pageInfo.hasNextPage", equalTo(true))
        .body("data.articles.pageInfo.hasPreviousPage", equalTo(false))
        .body("data.articles.pageInfo.endCursor", notNullValue());
    String endCursor = page1.path("data.articles.pageInfo.endCursor");

    graphql(null, ARTICLES_PAGE, map("first", 2, "after", endCursor, "author", author.username))
        .then()
        .statusCode(200)
        .body("data.articles.edges.node.slug", contains(a))
        .body("data.articles.pageInfo.hasNextPage", equalTo(false));
  }

  @Test
  void articlesPageBackwardWithLastAndBefore() {
    Account author = register();
    String a = createArticle(author);
    tick();
    String b = createArticle(author);
    tick();
    String c = createArticle(author);

    Response last = graphql(null, ARTICLES_PAGE, map("last", 2, "author", author.username));
    last.then().statusCode(200);
    List<String> slugs = last.path("data.articles.edges.node.slug");
    org.junit.jupiter.api.Assertions.assertEquals(2, slugs.size());
    org.junit.jupiter.api.Assertions.assertTrue(
        List.of(a, b, c).containsAll(slugs), "the page holds the author's own articles");
    boolean hasPrevious = last.path("data.articles.pageInfo.hasPreviousPage");
    org.junit.jupiter.api.Assertions.assertTrue(hasPrevious);

    String startCursor = last.path("data.articles.pageInfo.startCursor");
    Response before =
        graphql(
            null, ARTICLES_PAGE, map("last", 2, "before", startCursor, "author", author.username));
    before.then().statusCode(200);
    List<String> earlier = before.path("data.articles.edges.node.slug");
    org.junit.jupiter.api.Assertions.assertEquals(1, earlier.size());
    org.junit.jupiter.api.Assertions.assertFalse(slugs.contains(earlier.get(0)));
  }

  @Test
  void restAndGraphqlTimesAreIsoWithMilliseconds() {
    Account author = register();
    String slug = createArticle(author);
    addComment(author, slug, "hi");
    graphql(
            null,
            "query($s: String!) { article(slug: $s) { createdAt updatedAt"
                + " comments(first: 1) { edges { node { createdAt updatedAt } } } } }",
            map("s", slug))
        .then()
        .statusCode(200)
        .body("data.article.createdAt", matchesPattern(ISO_TIME))
        .body("data.article.updatedAt", matchesPattern(ISO_TIME))
        .body("data.article.comments.edges[0].node.createdAt", matchesPattern(ISO_TIME))
        .body("data.article.comments.edges[0].node.updatedAt", matchesPattern(ISO_TIME));
  }
}
