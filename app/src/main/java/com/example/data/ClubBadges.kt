package com.example.data

data class ClubBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressLabel: String
)

object ClubBadges {
    fun computeFor(profile: UserProfile): List<ClubBadge> {
        val totalGames = profile.wins + profile.draws + profile.losses
        val rank = profile.resolvedRank()
        val hasTitle = rank != ChessRank.NONE || profile.elo >= 1200L
        val isGm = rank == ChessRank.GM || profile.elo >= 1700L

        return listOf(
            ClubBadge(
                id = "first_win",
                title = "Pierwsza Krew",
                description = "Wygraj swoją pierwszą partię klubową",
                unlocked = profile.wins >= 1L,
                progressLabel = "${profile.wins.coerceAtMost(1L)}/1"
            ),
            ClubBadge(
                id = "active_member",
                title = "Aktywny Gracz",
                description = "Rozegraj co najmniej 5 partii rankingowych",
                unlocked = totalGames >= 5L,
                progressLabel = "${totalGames.coerceAtMost(5L)}/5"
            ),
            ClubBadge(
                id = "club_veteran",
                title = "Weteran Klubu",
                description = "Rozegraj 15 partii w Szachy FSB",
                unlocked = totalGames >= 15L,
                progressLabel = "${totalGames.coerceAtMost(15L)}/15"
            ),
            ClubBadge(
                id = "tactician",
                title = "Taktyk",
                description = "Rozwiąż 3 zagadki taktyczne",
                unlocked = profile.puzzlesSolved >= 3L,
                progressLabel = "${profile.puzzlesSolved.coerceAtMost(3L)}/3"
            ),
            ClubBadge(
                id = "puzzle_master",
                title = "Mistrz Taktyki",
                description = "Rozwiąż 10 zagadek taktycznych",
                unlocked = profile.puzzlesSolved >= 10L,
                progressLabel = "${profile.puzzlesSolved.coerceAtMost(10L)}/10"
            ),
            ClubBadge(
                id = "titled_player",
                title = "Mistrzowski Tytuł",
                description = "Osiągnij rangę CM, RM, IM lub GM (1200+ Elo)",
                unlocked = hasTitle,
                progressLabel = if (hasTitle) rank.code.takeIf { it != "NONE" } ?: "CM" else "${profile.elo}/1200"
            ),
            ClubBadge(
                id = "grandmaster",
                title = "Arcymistrz FSB",
                description = "Osiągnij elitarną rangę GM (1700+ Elo)",
                unlocked = isGm,
                progressLabel = if (isGm) "GM" else "${profile.elo}/1700"
            )
        )
    }
}
