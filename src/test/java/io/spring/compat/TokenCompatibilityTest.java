package io.spring.compat;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

/**
 * Tokens are built here with the JDK only, the way the current release builds them: HS512, the raw
 * bytes of {@code jwt.secret} as the key, and the claims {@code sub} and {@code exp}. The token
 * library under upgrade is deliberately not used.
 */
class TokenCompatibilityTest extends ReleaseCompatibilityTestBase {

  private static String base64Url(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static String base64Url(String text) {
    return base64Url(text.getBytes(StandardCharsets.UTF_8));
  }

  private static String sign(String header, String payload, String secret) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA512");
    mac.init(new SecretKeySpec(secret.getBytes(), "HmacSHA512"));
    String signingInput = base64Url(header) + "." + base64Url(payload);
    return signingInput
        + "."
        + base64Url(mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII)));
  }

  private String secret() {
    return environment.getRequiredProperty("jwt.secret");
  }

  private String payload(String userId, long expSeconds) {
    return "{\"sub\":\"" + userId + "\",\"exp\":" + expSeconds + "}";
  }

  private long now() {
    return System.currentTimeMillis() / 1000;
  }

  private String token(String userId, long expSeconds) throws Exception {
    return sign("{\"alg\":\"HS512\"}", payload(userId, expSeconds), secret());
  }

  @Test
  void tokenIssuedAlmostADayAgoIsAccepted() throws Exception {
    // Issued 24 hours minus five minutes ago, so it expires five minutes from now.
    mvc.perform(getAs(token(ALICE_ID, now() + 300), "/user"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.user.username").value("alice"))
        .andExpect(jsonPath("$.user.email").value("alice@example.test"));
    mvc.perform(getAs(token(BOB_ID, now() + 86400), "/user"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.user.username").value("bob"));
  }

  @Test
  void theAppliedTokenIsCurrentFormat() throws Exception {
    // A token the application issues now is accepted too, and has the same header as ours.
    String issued = loginToken("carol");
    org.junit.jupiter.api.Assertions.assertEquals(
        base64Url("{\"alg\":\"HS512\"}"), issued.split("\\.")[0]);
    mvc.perform(getAs(issued, "/user")).andExpect(status().isOk());
  }

  @Test
  void expiredTokenIsRejected() throws Exception {
    mvc.perform(getAs(token(ALICE_ID, now() - 3600), "/user")).andExpect(status().isUnauthorized());
    mvc.perform(getAs(token(ALICE_ID, now() - 86400), "/user"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void forgedTokenIsRejected() throws Exception {
    String wrongKey = sign("{\"alg\":\"HS512\"}", payload(ALICE_ID, now() + 300), "another-key");
    mvc.perform(getAs(wrongKey, "/user")).andExpect(status().isUnauthorized());

    // Another user's id in the payload, with the signature of the original payload.
    String[] parts = token(ALICE_ID, now() + 300).split("\\.");
    String altered = parts[0] + "." + base64Url(payload(BOB_ID, now() + 300)) + "." + parts[2];
    mvc.perform(getAs(altered, "/user")).andExpect(status().isUnauthorized());
  }

  @Test
  void unsignedTokenIsRejected() throws Exception {
    String unsigned =
        base64Url("{\"alg\":\"none\"}") + "." + base64Url(payload(ALICE_ID, now() + 300)) + ".";
    mvc.perform(getAs(unsigned, "/user")).andExpect(status().isUnauthorized());
  }

  @Test
  void malformedTokenIsRejected() throws Exception {
    String valid = token(ALICE_ID, now() + 300);
    String[] bad = {
      "garbage",
      "only.two",
      valid + ".extra",
      "!!!.@@@.###",
      valid.substring(0, valid.lastIndexOf('.') + 1) + "not-a-signature"
    };
    for (String token : bad) {
      mvc.perform(getAs(token, "/user")).andExpect(status().isUnauthorized());
    }
    mvc.perform(getAs(null, "/user")).andExpect(status().isUnauthorized());
  }
}
