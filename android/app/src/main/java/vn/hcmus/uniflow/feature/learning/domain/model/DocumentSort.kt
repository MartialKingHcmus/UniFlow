package vn.hcmus.uniflow.feature.learning.domain.model

enum class DocumentSort(val label: String) {
    NEWEST("Mới nhất"),
    OLDEST("Cũ nhất"),
    NAME_ASC("Tên A–Z"),
    SIZE_DESC("Dung lượng"),
}
