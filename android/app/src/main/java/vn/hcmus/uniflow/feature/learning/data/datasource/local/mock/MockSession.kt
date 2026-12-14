package vn.hcmus.uniflow.feature.learning.data.datasource.local.mock

object MockSession {
    const val DEFAULT_UID = "mock_uid_an"
    const val OTHER_UID = "mock_uid_other"

    @Volatile
    var currentUid: String = DEFAULT_UID

    fun reset() {
        currentUid = DEFAULT_UID
    }
}
