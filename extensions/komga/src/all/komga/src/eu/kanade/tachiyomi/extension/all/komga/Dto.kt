package eu.kanade.tachiyomi.extension.all.komga

import keiyoushi.source.model.SManga
import kotlinx.serialization.Serializable
import org.apache.commons.text.StringSubstitutor

interface ConvertibleToSManga {
    fun toSManga(baseUrl: String): SManga
}

@Serializable
class PageWrapperDto<T>(
    val content: List<T>,
    val last: Boolean,
)

@Serializable
class LibraryDto(
    val id: String,
    val name: String,
)

@Serializable
class SeriesDto(
    val id: String,
    val booksCount: Int,
    val metadata: SeriesMetadataDto,
    val booksMetadata: BookMetadataAggregationDto,
) : ConvertibleToSManga {
    override fun toSManga(baseUrl: String) = SManga.create().apply {
        title = metadata.title
        url = "$baseUrl/api/v1/series/$id"
        thumbnailUrl = "$url/thumbnail"
        status = when {
            metadata.status == "ENDED" && metadata.totalBookCount != null && booksCount < metadata.totalBookCount -> SManga.Status.PUBLISHING_FINISHED
            metadata.status == "ENDED" -> SManga.Status.COMPLETED
            metadata.status == "ONGOING" -> SManga.Status.ONGOING
            metadata.status == "ABANDONED" -> SManga.Status.CANCELLED
            metadata.status == "HIATUS" -> SManga.Status.ON_HIATUS
            else -> SManga.Status.UNKNOWN
        }
        genre = (metadata.genres + metadata.tags + booksMetadata.tags).sorted().distinct().joinToString()
        description = metadata.summary.ifBlank { booksMetadata.summary }
        booksMetadata.authors.groupBy({ it.role }, { it.name }).let { map ->
            author = map["writer"]?.distinct()?.joinToString()
            artist = map["penciller"]?.distinct()?.joinToString()
        }
    }
}

@Serializable
class SeriesMetadataDto(
    val status: String,
    val title: String,
    val summary: String,
    val genres: Set<String>,
    val tags: Set<String>,
    val totalBookCount: Int? = null,
)

@Serializable
class BookMetadataAggregationDto(
    val authors: List<AuthorDto> = emptyList(),
    val tags: Set<String> = emptySet(),
    val summary: String,
)

@Serializable
class BookDto(
    val id: String,
    val seriesTitle: String,
    val created: String?,
    val fileLastModified: String,
    val sizeBytes: Long,
    val size: String,
    val media: MediaDto,
    val metadata: BookMetadataDto,
) : ConvertibleToSManga {
    fun getChapterName(template: String, isFromReadList: Boolean, mangaTitle: String): String {
        val values = hashMapOf(
            "title" to metadata.title,
            "seriesTitle" to seriesTitle,
            "number" to metadata.number,
            "createdDate" to created,
            "releaseDate" to metadata.releaseDate,
            "size" to size,
            "sizeBytes" to sizeBytes.toString(),
        )
        val sub = StringSubstitutor(values, "{", "}")

        return buildString {
            if (isFromReadList) {
                append(seriesTitle)
                append(" ")
            }

            append(sub.replace(template))
        }.takeIf {
            it != mangaTitle
        } ?: "\u200B$mangaTitle" // Avoid app trimming to empty
    }

    override fun toSManga(baseUrl: String) = SManga.create().apply {
        title = metadata.title
        url = "$baseUrl/api/v1/books/$id"
        thumbnailUrl = "$url/thumbnail"
        status = SManga.Status.UNKNOWN
        genre = metadata.tags.joinToString()
        description = metadata.summary
        author = metadata.authors.joinToString { it.name }
        artist = author
    }
}

@Serializable
class MediaDto(
    val mediaProfile: String = "DIVINA",
    val epubDivinaCompatible: Boolean = false,
)

@Serializable
class PageDto(
    val number: Int,
    val mediaType: String,
)

@Serializable
class BookMetadataDto(
    val title: String,
    val summary: String,
    val number: String,
    val numberSort: Float,
    val releaseDate: String?,
    val authors: List<AuthorDto>,
    val tags: Set<String>,
)

@Serializable
class AuthorDto(
    val name: String,
    val role: String,
)

@Serializable
class CollectionDto(
    val id: String,
    val name: String,
    val ordered: Boolean,
)

@Serializable
class ReadListDto(
    val id: String,
    val name: String,
    val summary: String,
) : ConvertibleToSManga {
    override fun toSManga(baseUrl: String) = SManga.create().apply {
        title = name
        description = summary
        url = "$baseUrl/api/v1/readlists/$id"
        thumbnailUrl = "$url/thumbnail"
        status = SManga.Status.UNKNOWN
    }
}

@Serializable
class SearchDto(
    private val condition: ConditionDto,
    private val fullTextSearch: String? = null,
)

@Serializable
class ConditionDto(
    private val allOf: List<ConditionDto>? = null,
    private val anyOf: List<ConditionDto>? = null,
    private val deleted: OperatorDto<String>? = null,
    private val libraryId: OperatorDto<String>? = null,
    private val collectionId: OperatorDto<String>? = null,
    private val readStatus: OperatorDto<String>? = null,
    private val seriesStatus: OperatorDto<String>? = null,
    private val genre: OperatorDto<String>? = null,
    private val tag: OperatorDto<String>? = null,
    private val publisher: OperatorDto<String>? = null,
    private val author: OperatorDto<AuthorMatchDto>? = null,
)

@Serializable
class OperatorDto<T>(private val operator: String, private val value: T? = null)

@Serializable
class AuthorMatchDto(private val name: String, private val role: String)
