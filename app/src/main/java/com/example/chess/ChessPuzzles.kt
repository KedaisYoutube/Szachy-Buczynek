package com.example.chess

data class ChessPuzzle(
    val id: String,
    val title: String,
    val themePl: String,
    val difficultyElo: Int,
    val fen: String,
    val solutionUci: List<String>,
    val hintPl: String
)

object ChessPuzzles {
    val all: List<ChessPuzzle> = listOf(
        ChessPuzzle(
            id = "p01",
            title = "Mat na ostatniej linii",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 900,
            fen = "6k1/5ppp/8/8/8/8/8/4R1K1 w - - 0 1",
            solutionUci = listOf("e1e8"),
            hintPl = "Wykorzystaj słabą ósmą linię czarnego króla."
        ),
        ChessPuzzle(
            id = "p02",
            title = "Klasyczny Mat Szewski",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 950,
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionUci = listOf("h5f7"),
            hintPl = "Punkt f7 jest najsłabszym polem w obozie czarnych."
        ),
        ChessPuzzle(
            id = "p03",
            title = "Duszący Mat Skoczkiem",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1150,
            fen = "6rk/6pp/8/6N1/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("g5f7"),
            hintPl = "Czarny król jest całkowicie zablokowany przez własne figury."
        ),
        ChessPuzzle(
            id = "p04",
            title = "Mat Arabski",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1100,
            fen = "7k/8/5N2/8/8/8/7R/6K1 w - - 0 1",
            solutionUci = listOf("h2h7"),
            hintPl = "Skoczek i wieża idealnie współpracują w narożniku planszy."
        ),
        ChessPuzzle(
            id = "p05",
            title = "Mat na g7 z Baterią",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1050,
            fen = "3r2k1/5ppp/4pB2/8/8/6Q1/8/6K1 w - - 0 1",
            solutionUci = listOf("g3g7"),
            hintPl = "Goniec na f6 osłania wejście hetmana tuż przed króla."
        ),
        ChessPuzzle(
            id = "p06",
            title = "Mat Bodena",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1250,
            fen = "2kr4/3p4/8/8/8/6B1/4B3/6K1 w - - 0 1",
            solutionUci = listOf("e2a6"),
            hintPl = "Para gońców może przeciąć wszystkie drogi ucieczki króla."
        ),
        ChessPuzzle(
            id = "p07",
            title = "Mat Epoletowy",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1150,
            fen = "3rkr2/8/3P4/8/8/8/4Q3/6K1 w - - 0 1",
            solutionUci = listOf("e2e7"),
            hintPl = "Własne wieże zabierają królowi pola ucieczki po bokach."
        ),
        ChessPuzzle(
            id = "p08",
            title = "Promocja z Matem",
            themePl = "Mat w 1 ruchu",
            difficultyElo = 1200,
            fen = "4r1k1/3P1ppp/8/8/8/8/8/6K1 w - - 0 1",
            solutionUci = listOf("d7e8q"),
            hintPl = "Zbij wieżę pionem i przemień go w hetmana!"
        ),
        ChessPuzzle(
            id = "p09",
            title = "Podwójne Uderzenie Wież",
            themePl = "Mat w 2 ruchach",
            difficultyElo = 1300,
            fen = "3r2k1/5ppp/8/8/8/8/4R3/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hintPl = "Poświęć pierwszą wieżę na e8, aby druga dokończyła dzieła."
        ),
        ChessPuzzle(
            id = "p10",
            title = "Mat Anastazji",
            themePl = "Mat w 2 ruchach",
            difficultyElo = 1450,
            fen = "5r1k/4Nppp/8/8/8/8/7Q/2K1R3 w - - 0 1",
            solutionUci = listOf("h2h7", "h8h7", "e1h1"),
            hintPl = "Poświęć hetmana na h7, aby otworzyć linię h dla wieży!"
        ),
        ChessPuzzle(
            id = "p11",
            title = "Dziedzictwo Philidora",
            themePl = "Mat w 2 ruchach",
            difficultyElo = 1500,
            fen = "5r1k/6pp/7N/8/2Q5/8/8/6K1 w - - 0 1",
            solutionUci = listOf("c4g8", "f8g8", "h6f7"),
            hintPl = "Zmuś wieżę do zablokowania pola g8 poświęceniem hetmana."
        ),
        ChessPuzzle(
            id = "p12",
            title = "Kontratak Czarnych na 1. Linii",
            themePl = "Mat w 1 ruchu (Czarne)",
            difficultyElo = 1150,
            fen = "6k1/8/8/8/8/8/4rPPP/6K1 b - - 0 1",
            solutionUci = listOf("e2e1"),
            hintPl = "Biały król nie ma okienka na drugiej linii — zejdź wieżą na e1!"
        )
    )
}
