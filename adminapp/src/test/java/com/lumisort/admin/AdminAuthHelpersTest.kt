package com.lumisort.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAuthHelpersTest {
  @Test
  fun isOwnerEmail_acceptsCaseInsensitiveAndWhitespace() {
    assertTrue(AdminFirebase.isOwnerEmail("sarkarlepika888@gmail.com"))
    assertTrue(AdminFirebase.isOwnerEmail("SarkarLepika888@Gmail.Com"))
    assertTrue(AdminFirebase.isOwnerEmail("  SARKARLEPIKA888@GMAIL.COM  "))
    assertFalse(AdminFirebase.isOwnerEmail("other@gmail.com"))
    assertFalse(AdminFirebase.isOwnerEmail(""))
    assertFalse(AdminFirebase.isOwnerEmail(null))
  }

  @Test
  fun hashAdminPassword_normalizesUnicodeNfc() {
    val composed = "caf\u00e9123"
    val decomposed = "cafe\u0301123"
    assertEquals(
      AdminFirebase.hashAdminPassword(composed),
      AdminFirebase.hashAdminPassword(decomposed),
    )
    assertEquals(
      AdminFirebase.hashAdminPassword("  secret  "),
      AdminFirebase.hashAdminPassword("secret"),
    )
    assertEquals(64, AdminFirebase.hashAdminPassword("secret").length)
  }

  @Test
  fun verifyAdminSecret_acceptsNfcLegacyAndHint() {
    val composedHash = AdminFirebase.hashAdminPassword("caf\u00e9123")
    val legacyDecomposedHash = AdminFirebase.hashAdminPasswordLegacy("cafe\u0301123")

    assertTrue(AdminFirebase.verifyAdminSecret("cafe\u0301123", composedHash, "", isHintOnly = false))
    assertTrue(AdminFirebase.verifyAdminSecret("cafe\u0301123", legacyDecomposedHash, "", isHintOnly = false))
    assertTrue(AdminFirebase.verifyAdminSecret("  My  Hint  ", composedHash, "my hint", isHintOnly = false))
    assertTrue(AdminFirebase.verifyAdminSecret("my hint", composedHash, "My  Hint", isHintOnly = true))

    assertFalse(AdminFirebase.verifyAdminSecret("wrongpass", composedHash, "my hint", isHintOnly = false))
    assertFalse(AdminFirebase.verifyAdminSecret("caf\u00e9123", composedHash, "my hint", isHintOnly = true))
    assertFalse(AdminFirebase.verifyAdminSecret("   ", composedHash, "my hint", isHintOnly = false))
  }
}
