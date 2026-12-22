package io.spring.apitest;

import static org.hamcrest.Matchers.equalTo;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class TokensTest extends ApiTestBase {
  private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

  @Test
  void theTokenHeaderSignsIn() {
    Account account = register();
    as(account).get("/user").then().statusCode(200).body("user.email", equalTo(account.email));
  }

  @Test
  void noHeaderDoesNotSignIn() {
    anonymous().get("/user").then().statusCode(401);
  }

  @Test
  void aTokenSchemeWithoutAValueDoesNotSignIn() {
    anonymous().header("Authorization", "Token").get("/user").then().statusCode(401);
  }

  @Test
  void aMalformedTokenDoesNotSignIn() {
    as("not-a-jwt").get("/user").then().statusCode(401);
  }

  @Test
  void aChangedSignatureDoesNotSignIn() {
    Account account = register();
    String[] parts = account.token.split("\\.");
    String signature = parts[2];
    char first = signature.charAt(0);
    String changed = (first == 'A' ? 'B' : 'A') + signature.substring(1);
    as(parts[0] + "." + parts[1] + "." + changed).get("/user").then().statusCode(401);
  }

  @Test
  void aTokenSignedWithAnotherKeyDoesNotSignIn() {
    Account account = register();
    String forged = resign(account.token, "exp", futureSeconds(), "another-key-" + unique());
    as(forged).get("/user").then().statusCode(401);
  }

  @Test
  void aTokenWithTheServersKeyAndAFutureExpirySignsIn() throws IOException {
    Account account = register();
    String token = resign(account.token, "exp", futureSeconds(), serverSecret());
    as(token).get("/user").then().statusCode(200).body("user.email", equalTo(account.email));
  }

  @Test
  void anExpiredTokenDoesNotSignIn() throws IOException {
    Account account = register();
    long past = System.currentTimeMillis() / 1000 - 3600;
    String token = resign(account.token, "exp", past, serverSecret());
    as(token).get("/user").then().statusCode(401);
  }

  @Test
  void aFreshTokenIsValidForAboutADay() throws Exception {
    long before = System.currentTimeMillis() / 1000;
    Account account = register();
    long after = System.currentTimeMillis() / 1000;
    Map<?, ?> payload = payload(account.token);
    long exp = ((Number) payload.get("exp")).longValue();
    org.junit.jupiter.api.Assertions.assertTrue(
        exp >= before + 86400 - 5 && exp <= after + 86400 + 5,
        "exp should be about 24 hours after registration");
  }

  private static long futureSeconds() {
    return System.currentTimeMillis() / 1000 + 3600;
  }

  private static Map<?, ?> payload(String token) throws IOException {
    byte[] json = Base64.getUrlDecoder().decode(token.split("\\.")[1]);
    return JSON.readValue(json, Map.class);
  }

  /** Reads the secret the running application was built with. */
  private static String serverSecret() throws IOException {
    String path = System.getProperty("apitest.applicationProperties");
    Properties properties = new Properties();
    try (InputStream in = new FileInputStream(path)) {
      properties.load(in);
    }
    return properties.getProperty("jwt.secret");
  }

  /** Builds an HS512 token with the payload of the given token and one claim replaced. */
  private static String resign(String token, String claim, Object value, String secret) {
    try {
      @SuppressWarnings("unchecked")
      Map<String, Object> payload = (Map<String, Object>) payload(token);
      payload.put(claim, value);
      String header =
          ENCODER.encodeToString("{\"alg\":\"HS512\"}".getBytes(StandardCharsets.UTF_8));
      String body = ENCODER.encodeToString(JSON.writeValueAsBytes(payload));
      String signingInput = header + "." + body;
      Mac mac = Mac.getInstance("HmacSHA512");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
      return signingInput
          + "."
          + ENCODER.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
