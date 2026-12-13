package vn.hcmus.uniflow.core.auth

object AuthInput {
    fun emailError(value: String): String? = when {
        value.isBlank() -> "Nhập email của bạn."
        value.trim().length > 254 -> "Email quá dài."
        !Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+").matches(value.trim()) -> "Email chưa đúng định dạng."
        else -> null
    }
    fun passwordError(value: String, creating: Boolean): String? = when {
        value.isBlank() -> "Nhập mật khẩu."
        creating && value.length < 6 -> "Mật khẩu mới cần ít nhất 6 ký tự."
        else -> null
    }
    fun firebaseMessage(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Email chưa đúng định dạng."
        "ERROR_WEAK_PASSWORD" -> "Mật khẩu chưa đáp ứng yêu cầu. Chọn mật khẩu mạnh hơn."
        "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> "Email này đã có tài khoản. Thử phương thức đăng nhập đã dùng trước đó."
        "ERROR_OPERATION_NOT_ALLOWED" -> "Phương thức đăng nhập này chưa được bật. Liên hệ người quản lý ứng dụng."
        "ERROR_USER_DISABLED" -> "Tài khoản này đã bị vô hiệu hóa. Liên hệ người quản lý ứng dụng."
        "ERROR_TOO_MANY_REQUESTS" -> "Bạn đã thử nhiều lần. Vui lòng đợi một lúc rồi thử lại."
        "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> "Email hoặc mật khẩu chưa đúng."
        "ERROR_WEB_CLIENT_ID_MISMATCH" -> "Đăng nhập Google chưa sẵn sàng. Liên hệ người quản lý ứng dụng."
        else -> "Chưa đăng nhập được. Kiểm tra kết nối và thử lại."
    }
}
