package io.spring.apitest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

class AccountsTest extends ApiTestBase {

  @Test
  void registerAnswers201WithTheUserAndAToken() {
    String id = unique();
    registerRaw("r" + id + "@example.com", "r" + id, "secret-" + id)
        .then()
        .statusCode(201)
        .body("user.email", equalTo("r" + id + "@example.com"))
        .body("user.username", equalTo("r" + id))
        .body("user.token", notNullValue())
        .body("user.bio", equalTo(""))
        .body("user.image", notNullValue());
  }

  @Test
  void loginWithTheRightCredentialsAnswersTheUserAndAToken() {
    Account account = register();
    anonymous()
        .body(map("user", map("email", account.email, "password", account.password)))
        .post("/users/login")
        .then()
        .statusCode(200)
        .body("user.email", equalTo(account.email))
        .body("user.username", equalTo(account.username))
        .body("user.token", notNullValue());
  }

  @Test
  void loginWithAWrongPasswordAnswers422WithTheMessage() {
    Account account = register();
    anonymous()
        .body(map("user", map("email", account.email, "password", "wrong-" + unique())))
        .post("/users/login")
        .then()
        .statusCode(422)
        .body("message", equalTo("invalid email or password"))
        .body("size()", equalTo(1));
  }

  @Test
  void loginWithAnUnknownEmailAnswers422WithTheMessage() {
    anonymous()
        .body(map("user", map("email", "nobody" + unique() + "@example.com", "password", "x")))
        .post("/users/login")
        .then()
        .statusCode(422)
        .body("message", equalTo("invalid email or password"))
        .body("size()", equalTo(1));
  }

  @Test
  void theCurrentUserIsAnsweredWithTheToken() {
    Account account = register();
    as(account)
        .get("/user")
        .then()
        .statusCode(200)
        .body("user.email", equalTo(account.email))
        .body("user.username", equalTo(account.username))
        .body("user.token", equalTo(account.token));
  }

  @Test
  void updatingOnlyTheBioKeepsEmailAndUsername() {
    Account account = register();
    String bio = "bio " + unique();
    as(account)
        .body(map("user", map("bio", bio)))
        .put("/user")
        .then()
        .statusCode(200)
        .body("user.bio", equalTo(bio))
        .body("user.email", equalTo(account.email))
        .body("user.username", equalTo(account.username));
    as(account)
        .get("/user")
        .then()
        .statusCode(200)
        .body("user.bio", equalTo(bio))
        .body("user.email", equalTo(account.email))
        .body("user.username", equalTo(account.username));
  }

  @Test
  void aDuplicateEmailAnswers422WithAnErrorUnderEmail() {
    Account account = register();
    registerRaw(account.email, "other" + unique(), "pw")
        .then()
        .statusCode(422)
        .body("errors.email", contains("duplicated email"))
        .body("errors.username", equalTo(null));
  }

  @Test
  void aDuplicateUsernameAnswers422WithAnErrorUnderUsername() {
    Account account = register();
    registerRaw("other" + unique() + "@example.com", account.username, "pw")
        .then()
        .statusCode(422)
        .body("errors.username", contains("duplicated username"))
        .body("errors.email", equalTo(null));
  }

  @Test
  void aRegistrationDoesNotChangeAnotherUser() {
    Account first = register();
    Account second = register();
    as(first)
        .get("/user")
        .then()
        .body("user.username", equalTo(first.username))
        .body("user.username", not(equalTo(second.username)));
  }
}
