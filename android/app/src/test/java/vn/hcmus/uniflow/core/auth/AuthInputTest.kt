package vn.hcmus.uniflow.core.auth

import org.junit.Assert.*
import org.junit.Test

class AuthInputTest {
    @Test fun emailAcceptsCommonAddressesAndRejectsWhitespaceAndMalformedInput() {
        for (value in listOf("nam@example.com", " Nam+test@example.com ")) assertNull(AuthInput.emailError(value))
        for (value in listOf("", "  ", "nam", "nam@", "@example.com", "n am@example.com", "nam@@example.com", "x".repeat(255) + "@example.com"))
            assertNotNull(value, AuthInput.emailError(value))
    }
    @Test fun signInDoesNotApplyNewAccountPasswordPolicy() {
        assertNull(AuthInput.passwordError("abc", creating = false))
        assertNotNull(AuthInput.passwordError("abc", creating = true))
        assertNotNull(AuthInput.passwordError("      ", creating = true))
        assertNull(AuthInput.passwordError(" a b c ", creating = true))
        assertNotNull(AuthInput.passwordError("", creating = false))
    }
    @Test fun invalidLoginVariantsHaveTheSameUserFacingMessage() {
        val messages = listOf("ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD").map(AuthInput::firebaseMessage)
        assertEquals(1, messages.distinct().size)
    }
    @Test fun disabledProviderAndLinkedAccountErrorsSuggestDifferentRecovery() {
        assertTrue(AuthInput.firebaseMessage("ERROR_OPERATION_NOT_ALLOWED").contains("chưa được bật"))
        assertTrue(AuthInput.firebaseMessage("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL").contains("đã dùng trước đó"))
        assertEquals(AuthInput.firebaseMessage("ERROR_EMAIL_ALREADY_IN_USE"), AuthInput.firebaseMessage("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL"))
        assertFalse(AuthInput.firebaseMessage("UNEXPECTED_PRIVATE_SERVER_DETAIL").contains("UNEXPECTED_PRIVATE_SERVER_DETAIL"))
    }
}
