package valheim.council.domain

import java.time.LocalDate

/** Which of the two configured categories a channel currently lives in. */
enum class Category {
    ACTIVE,
    ARCHIVE,
}

/**
 * A text channel in one of the two Council categories, with its topic already parsed.
 *
 * Channels whose topic has no valid `member:` tag never reach this type: the [StateReader]
 * drops them, so the reconciler can never touch them.
 */
data class CouncilChannel(
    val id: Long,
    val category: Category,
    val name: String,
    /** Discord user id read from the `member:<id>` topic tag. */
    val memberId: Long,
    /** `archived:<date>` topic tag, or null when absent or unparseable. */
    val archivedDate: LocalDate?,
)
