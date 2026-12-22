package io.spring.compat;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** An earlier release's database still reads back intact through the REST API. */
class DatabaseCompatibilityTest extends ReleaseCompatibilityTestBase {

  @Test
  void everyUserCanStillLogIn() throws Exception {
    String[][] users = {
      {"alice", "Alice writes about Java."},
      {"bob", "Bob likes databases."},
      {"carol", "Carol, with ünïcode ✓"}
    };
    for (String[] user : users) {
      mvc.perform(login(user[0] + "@example.test", "password-" + user[0]))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.user.username").value(user[0]))
          .andExpect(jsonPath("$.user.email").value(user[0] + "@example.test"))
          .andExpect(jsonPath("$.user.bio").value(user[1]))
          .andExpect(jsonPath("$.user.image").value("https://img.example.test/" + user[0] + ".png"))
          .andExpect(jsonPath("$.user.token").value(not(emptyOrNullString())));
    }
  }

  @Test
  void wrongPasswordIsRejected() throws Exception {
    mvc.perform(login("alice@example.test", "password-bob"))
        .andExpect(status().isUnprocessableContent());
    mvc.perform(login("nobody@example.test", "password-alice"))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void profilesShowFollows() throws Exception {
    mvc.perform(getAs(null, "/profiles/bob"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.profile.username").value("bob"))
        .andExpect(jsonPath("$.profile.bio").value("Bob likes databases."))
        .andExpect(jsonPath("$.profile.image").value("https://img.example.test/bob.png"))
        .andExpect(jsonPath("$.profile.following").value(false));
    // alice follows bob, bob follows carol, carol follows nobody.
    mvc.perform(getAs(loginToken("alice"), "/profiles/bob"))
        .andExpect(jsonPath("$.profile.following").value(true));
    mvc.perform(getAs(loginToken("bob"), "/profiles/carol"))
        .andExpect(jsonPath("$.profile.following").value(true));
    mvc.perform(getAs(loginToken("bob"), "/profiles/alice"))
        .andExpect(jsonPath("$.profile.following").value(false));
    mvc.perform(getAs(loginToken("carol"), "/profiles/alice"))
        .andExpect(jsonPath("$.profile.following").value(false));
    mvc.perform(getAs(loginToken("carol"), "/profiles/bob"))
        .andExpect(jsonPath("$.profile.following").value(false));
  }

  @Test
  void articleKeepsEveryFieldAndTimeToTheMillisecond() throws Exception {
    mvc.perform(getAs(null, "/articles/first-post"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.article.title").value("First Post"))
        .andExpect(jsonPath("$.article.description").value("desc 0"))
        .andExpect(jsonPath("$.article.body").value("body 0"))
        .andExpect(jsonPath("$.article.tagList", containsInAnyOrder("java", "spring")))
        .andExpect(jsonPath("$.article.author.username").value("alice"))
        .andExpect(jsonPath("$.article.createdAt").value(FIRST_ISO))
        .andExpect(jsonPath("$.article.updatedAt").value(FIRST_ISO));
    mvc.perform(getAs(null, "/articles/second-post"))
        .andExpect(jsonPath("$.article.createdAt").value(SECOND_ISO))
        .andExpect(jsonPath("$.article.updatedAt").value(SECOND_ISO));
    mvc.perform(getAs(null, "/articles/third-post"))
        .andExpect(jsonPath("$.article.createdAt").value(THIRD_ISO));
    mvc.perform(getAs(null, "/articles/fourth-post"))
        .andExpect(jsonPath("$.article.createdAt").value(FOURTH_ISO));
  }

  @Test
  void favoritesShowPerReader() throws Exception {
    mvc.perform(getAs(loginToken("bob"), "/articles/first-post"))
        .andExpect(jsonPath("$.article.favorited").value(true))
        .andExpect(jsonPath("$.article.favoritesCount").value(2));
    mvc.perform(getAs(loginToken("alice"), "/articles/first-post"))
        .andExpect(jsonPath("$.article.favorited").value(false));
    mvc.perform(getAs(loginToken("alice"), "/articles/third-post"))
        .andExpect(jsonPath("$.article.favorited").value(true))
        .andExpect(jsonPath("$.article.favoritesCount").value(1));
  }

  @Test
  void articleListsAndFilters() throws Exception {
    mvc.perform(getAs(null, "/articles"))
        .andExpect(jsonPath("$.articlesCount").value(4))
        .andExpect(
            jsonPath("$.articles[*].slug")
                .value(contains("fourth-post", "third-post", "second-post", "first-post")));
    mvc.perform(getAs(null, "/articles?favorited=bob"))
        .andExpect(jsonPath("$.articlesCount").value(1))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("first-post")));
    mvc.perform(getAs(null, "/articles?favorited=alice"))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("third-post")));
    mvc.perform(getAs(null, "/articles?author=alice"))
        .andExpect(jsonPath("$.articlesCount").value(2))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("fourth-post", "first-post")));
    mvc.perform(getAs(null, "/articles?tag=sqlite"))
        .andExpect(jsonPath("$.articlesCount").value(2))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("third-post", "second-post")));
  }

  @Test
  void feedHoldsTheFollowedAuthorsArticles() throws Exception {
    mvc.perform(getAs(loginToken("alice"), "/articles/feed"))
        .andExpect(jsonPath("$.articlesCount").value(1))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("second-post")));
    mvc.perform(getAs(loginToken("bob"), "/articles/feed"))
        .andExpect(jsonPath("$.articles[*].slug").value(contains("third-post")));
    mvc.perform(getAs(loginToken("carol"), "/articles/feed"))
        .andExpect(jsonPath("$.articlesCount").value(0));
  }

  @Test
  void commentsKeepBodyAuthorAndTimeToTheMillisecond() throws Exception {
    String[] authors = {"alice", "bob", "carol", "bob"};
    String[] bodies = {"comment by alice", "comment by bob", "comment by carol", "comment by bob"};
    mvc.perform(getAs(null, "/articles/second-post/comments"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.comments", hasSize(4)))
        .andExpect(jsonPath("$.comments[*].id").value(containsInAnyOrder(COMMENT_IDS)));
    for (int i = 0; i < COMMENT_IDS.length; i++) {
      String filter = "$.comments[?(@.id=='" + COMMENT_IDS[i] + "')]";
      mvc.perform(getAs(null, "/articles/second-post/comments"))
          .andExpect(jsonPath(filter + ".body").value(contains(bodies[i])))
          .andExpect(jsonPath(filter + ".author.username").value(contains(authors[i])))
          .andExpect(jsonPath(filter + ".createdAt").value(contains(COMMENT_ISO[i])))
          .andExpect(jsonPath(filter + ".updatedAt").value(contains(COMMENT_ISO[i])));
    }
    mvc.perform(getAs(null, "/articles/first-post/comments"))
        .andExpect(jsonPath("$.comments", hasSize(0)));
  }

  @Test
  void tagsAreListed() throws Exception {
    mvc.perform(getAs(null, "/tags"))
        .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring", "sqlite")));
  }
}
