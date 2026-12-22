package io.spring.apitest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import java.util.List;
import org.junit.jupiter.api.Test;

class ArticlesTest extends ApiTestBase {

  @Test
  void createShowUpdateAndDeleteByTheAuthor() {
    Account author = register();
    String id = unique();
    String title = "Hello World " + id;
    String slug = createArticleWithTitle(author, title, "t" + id);
    org.junit.jupiter.api.Assertions.assertEquals("hello-world-" + id, slug);

    anonymous()
        .get("/articles/" + slug)
        .then()
        .statusCode(200)
        .body("article.slug", equalTo(slug))
        .body("article.title", equalTo(title))
        .body("article.tagList", contains("t" + id))
        .body("article.author.username", equalTo(author.username))
        .body("article.favorited", equalTo(false));

    String newDescription = "changed " + id;
    as(author)
        .body(map("article", map("description", newDescription)))
        .put("/articles/" + slug)
        .then()
        .statusCode(200)
        .body("article.description", equalTo(newDescription))
        .body("article.title", equalTo(title));

    as(author).delete("/articles/" + slug).then().statusCode(204);
    anonymous().get("/articles/" + slug).then().statusCode(404);
  }

  @Test
  void listingByAuthorPagesNewestFirstAndCountsTheTotal() {
    Account author = register();
    String first = createArticle(author);
    tick();
    String second = createArticle(author);
    tick();
    String third = createArticle(author);

    anonymous()
        .queryParam("author", author.username)
        .get("/articles")
        .then()
        .statusCode(200)
        .body("articlesCount", equalTo(3))
        .body("articles.slug", contains(third, second, first));

    anonymous()
        .queryParam("author", author.username)
        .queryParam("limit", 1)
        .queryParam("offset", 1)
        .get("/articles")
        .then()
        .statusCode(200)
        .body("articlesCount", equalTo(3))
        .body("articles.slug", contains(second));

    anonymous()
        .queryParam("author", author.username)
        .queryParam("limit", 2)
        .get("/articles")
        .then()
        .body("articles.slug", contains(third, second));
  }

  @Test
  void theTagFilterReturnsOnlyMatchingArticles() {
    Account author = register();
    String tag = "tag" + unique();
    String tagged = createArticle(author, tag);
    createArticle(author, "other" + unique());

    anonymous()
        .queryParam("tag", tag)
        .get("/articles")
        .then()
        .statusCode(200)
        .body("articlesCount", equalTo(1))
        .body("articles.slug", contains(tagged));
    anonymous().get("/tags").then().statusCode(200).body("tags", hasItem(tag));
  }

  @Test
  void theFavoritedFilterReturnsOnlyFavoritedArticles() {
    Account author = register();
    Account fan = register();
    String liked = createArticle(author);
    createArticle(author);
    as(fan).post("/articles/" + liked + "/favorite").then().statusCode(200);

    anonymous()
        .queryParam("favorited", fan.username)
        .get("/articles")
        .then()
        .statusCode(200)
        .body("articlesCount", equalTo(1))
        .body("articles.slug", contains(liked));
  }

  @Test
  void theFeedHoldsOnlyFollowedAuthors() {
    Account reader = register();
    Account followed = register();
    Account stranger = register();
    String fromFollowed = createArticle(followed);
    String fromStranger = createArticle(stranger);
    as(reader).post("/profiles/" + followed.username + "/follow").then().statusCode(200);

    List<String> slugs =
        as(reader).get("/articles/feed").then().statusCode(200).extract().path("articles.slug");
    org.junit.jupiter.api.Assertions.assertEquals(List.of(fromFollowed), slugs);
    as(reader)
        .get("/articles/feed")
        .then()
        .body("articlesCount", equalTo(1))
        .body("articles.slug", not(hasItem(fromStranger)));
  }

  @Test
  void favoritingAndUnfavoritingChangesTheCount() {
    Account author = register();
    Account fan = register();
    Account otherFan = register();
    String slug = createArticle(author);

    as(fan)
        .post("/articles/" + slug + "/favorite")
        .then()
        .statusCode(200)
        .body("article.favorited", equalTo(true))
        .body("article.favoritesCount", equalTo(1));
    as(fan)
        .post("/articles/" + slug + "/favorite")
        .then()
        .statusCode(200)
        .body("article.favoritesCount", equalTo(1));
    as(otherFan)
        .post("/articles/" + slug + "/favorite")
        .then()
        .body("article.favoritesCount", equalTo(2));
    as(fan)
        .delete("/articles/" + slug + "/favorite")
        .then()
        .statusCode(200)
        .body("article.favorited", equalTo(false))
        .body("article.favoritesCount", equalTo(1));
    as(fan)
        .get("/articles/" + slug)
        .then()
        .body("article.favorited", equalTo(false))
        .body("article.favoritesCount", equalTo(1));
  }

  @Test
  void tagsListTheTagsOfArticles() {
    Account author = register();
    String a = "tag" + unique();
    String b = "tag" + unique();
    createArticle(author, a, b);
    anonymous()
        .get("/tags")
        .then()
        .statusCode(200)
        .body("tags", hasItem(a))
        .body("tags", hasItem(b));
  }

  @Test
  void aDeletedArticleKeepsItsTagInTheTagList() {
    Account author = register();
    String tag = "tag" + unique();
    String slug = createArticle(author, tag);
    as(author).delete("/articles/" + slug).then().statusCode(204);
    anonymous().get("/tags").then().statusCode(200).body("tags", hasItem(tag));
  }

  @Test
  void anEmptyListingForAnUnknownAuthorHasNoArticles() {
    anonymous()
        .queryParam("author", "nobody" + unique())
        .get("/articles")
        .then()
        .statusCode(200)
        .body("articles", hasSize(0))
        .body("articlesCount", equalTo(0));
  }

  @Test
  void twoArticlesOfOneAuthorHaveDifferentCreationTimes() {
    Account author = register();
    createArticle(author);
    tick();
    createArticle(author);
    List<String> times =
        anonymous()
            .queryParam("author", author.username)
            .get("/articles")
            .then()
            .extract()
            .path("articles.createdAt");
    org.junit.jupiter.api.Assertions.assertEquals(2, times.size());
    org.junit.jupiter.api.Assertions.assertNotEquals(times.get(0), times.get(1));
    org.junit.jupiter.api.Assertions.assertTrue(times.get(0).compareTo(times.get(1)) > 0);
  }
}
