package io.spring.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Cursors are decimal epoch milliseconds, as an earlier release emitted them. They are written here
 * as literals, not produced by the application, and the answers are compared by slug and comment
 * id.
 */
class CursorCompatibilityTest extends ReleaseCompatibilityTestBase {

  private List<String> slugs(String body) {
    return JsonPath.read(body, "$.data.articles.edges[*].node.slug");
  }

  private List<String> commentIds(String body) {
    return JsonPath.read(body, "$.data.article.comments.edges[*].node.id");
  }

  private String articles(String args) throws Exception {
    return graphql(
        "{ articles("
            + args
            + ") { edges { node { slug } }"
            + " pageInfo { hasNextPage hasPreviousPage } } }");
  }

  private String comments(String args) throws Exception {
    return graphql(
        "{ article(slug: \"second-post\") { comments("
            + args
            + ") { edges { node { id } }"
            + " pageInfo { hasNextPage hasPreviousPage } } } }");
  }

  @Test
  void forwardPagingFromAnOldArticleCursor() throws Exception {
    String body = articles("first: 2, after: \"1797950012599\"");
    assertEquals(Arrays.asList("third-post", "second-post"), slugs(body));
    assertEquals(true, JsonPath.read(body, "$.data.articles.pageInfo.hasNextPage"));

    body = articles("first: 5, after: \"1797950012017\"");
    assertEquals(Arrays.asList("second-post", "first-post"), slugs(body));
    assertEquals(false, JsonPath.read(body, "$.data.articles.pageInfo.hasNextPage"));
  }

  @Test
  void backwardPagingFromAnOldArticleCursor() throws Exception {
    String body = articles("last: 2, before: \"1797950011508\"");
    assertEquals(Arrays.asList("third-post", "second-post"), slugs(body));
    assertEquals(true, JsonPath.read(body, "$.data.articles.pageInfo.hasPreviousPage"));

    body = articles("last: 5, before: \"1797950012017\"");
    assertEquals(Arrays.asList("fourth-post"), slugs(body));
    assertEquals(false, JsonPath.read(body, "$.data.articles.pageInfo.hasPreviousPage"));
  }

  @Test
  void aCursorEqualToAnArticleTimeExcludesThatArticle() throws Exception {
    assertEquals(
        Arrays.asList("first-post"), slugs(articles("first: 5, after: \"1797950011567\"")));
    assertEquals(
        Arrays.asList("fourth-post"), slugs(articles("last: 5, before: \"1797950012017\"")));
  }

  @Test
  void cursorsKeepMillisecondPrecision() throws Exception {
    // first-post and second-post are 59 ms apart.
    assertEquals(
        Arrays.asList("first-post"), slugs(articles("first: 5, after: \"1797950011567\"")));
    assertEquals(
        Arrays.asList("second-post", "first-post"),
        slugs(articles("first: 5, after: \"1797950011568\"")));
    assertEquals(
        Arrays.asList("first-post"), slugs(articles("first: 5, after: \"1797950011509\"")));
    assertEquals(Arrays.asList(), slugs(articles("first: 5, after: \"1797950011508\"")));
  }

  @Test
  void forwardPagingOfCommentsFromOldCursors() throws Exception {
    String body = comments("first: 2, after: \"1797950014611\"");
    assertEquals(Arrays.asList(COMMENT_IDS[2], COMMENT_IDS[1]), commentIds(body));
    assertEquals(true, JsonPath.read(body, "$.data.article.comments.pageInfo.hasNextPage"));

    body = comments("first: 5, after: \"1797950014465\"");
    assertEquals(Arrays.asList(COMMENT_IDS[0]), commentIds(body));
    assertEquals(false, JsonPath.read(body, "$.data.article.comments.pageInfo.hasNextPage"));
  }

  @Test
  void backwardPagingOfCommentsFromOldCursors() throws Exception {
    String body = comments("last: 2, before: \"1797950014411\"");
    assertEquals(Arrays.asList(COMMENT_IDS[2], COMMENT_IDS[1]), commentIds(body));
    assertEquals(true, JsonPath.read(body, "$.data.article.comments.pageInfo.hasPreviousPage"));

    // The cursor of a comment excludes it, and one millisecond earlier includes it.
    assertEquals(
        Arrays.asList(COMMENT_IDS[3]), commentIds(comments("last: 5, before: \"1797950014556\"")));
    assertEquals(
        Arrays.asList(COMMENT_IDS[3], COMMENT_IDS[2]),
        commentIds(comments("last: 5, before: \"1797950014555\"")));
  }
}
