package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.text.Collator
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentType

fun filterAndSortDocuments(
    documents: List<DocumentItem>,
    query: String,
    filter: DocumentFilter,
    sort: DocumentSort,
): List<DocumentItem> {
    val filtered = documents.asSequence()
        .filter { it.status == DocumentStatus.READY }
        .filter { doc ->
            when (filter) {
                DocumentFilter.ALL -> true
                DocumentFilter.PDF -> doc.type == DocumentType.PDF
                DocumentFilter.IMAGE -> doc.type == DocumentType.IMAGE
                DocumentFilter.TEXT -> doc.type == DocumentType.TEXT
            }
        }
        .filter { doc -> matchesVietnameseQuery(query, doc.fileName) }

    val viCollator = Collator.getInstance(VIETNAMESE_LOCALE).apply {
        strength = Collator.PRIMARY
    }

    val comparator = when (sort) {
        DocumentSort.NEWEST -> compareByDescending<DocumentItem> { it.createdAt }
            .thenBy(viCollator) { it.fileName }
        DocumentSort.OLDEST -> compareBy<DocumentItem> { it.createdAt }
            .thenBy(viCollator) { it.fileName }
        DocumentSort.NAME_ASC -> compareBy<DocumentItem, String>(viCollator) { it.fileName }
            .thenByDescending { it.createdAt }
        DocumentSort.SIZE_DESC -> compareByDescending<DocumentItem> { it.sizeBytes }
            .thenBy(viCollator) { it.fileName }
    }

    return filtered.sortedWith(comparator).toList()
}
