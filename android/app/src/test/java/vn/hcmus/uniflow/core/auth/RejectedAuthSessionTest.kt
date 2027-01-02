package vn.hcmus.uniflow.core.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RejectedAuthSessionTest {
    @Test fun rejectedCredentialsRequireSigningInAgain() {
        assertTrue(isRejectedAuthResponse("ERROR_INTERNAL_ERROR", "An internal error has occurred. [ INVALID_REFRESH_TOKEN ]"))
        assertTrue(isRejectedAuthResponse("ERROR_USER_DISABLED", "Disabled"))
        assertTrue(isRejectedAuthResponse("ERROR_USER_TOKEN_EXPIRED", "Expired"))
    }

    @Test fun networkAndUnknownErrorsPreserveTheSession() {
        assertFalse(isRejectedAuthResponse("ERROR_NETWORK_REQUEST_FAILED", "Network unavailable"))
        assertFalse(isRejectedAuthResponse(null, "An internal error has occurred"))
        assertFalse(isRejectedAuthResponse("ERROR_TOO_MANY_REQUESTS", "Try later"))
    }
}
