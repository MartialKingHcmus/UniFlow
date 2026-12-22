package vn.hcmus.uniflow.feature.performance.domain.model

enum class RetakePolicy(val label: String) {
    BEST("Lấy điểm cao nhất"),
    LATEST("Lấy lần học gần nhất")
}

data class GradingPolicy(
    val id: String = "default",
    val retakePolicy: RetakePolicy = RetakePolicy.BEST,
    val verifiedWithUniversity: Boolean = false
)
