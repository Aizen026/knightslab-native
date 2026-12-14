package com.example.data.study

import com.example.model.EndgameDrill
import com.example.model.EndgameGoal
import com.example.model.StrategyLesson
import com.example.model.TacticPuzzle

/**
 * Curated offline mastery curriculum covering:
 * - 10 Middlegame Strategy & Positional Lessons (interactive walkthroughs)
 * - 16 Verified Tactical & Checkmating Pattern Puzzles (interactive board challenges)
 * - 10 Essential Theoretical Endgame Drills (playable live vs Stockfish 19)
 */
object MasteryCurriculum {

    val strategyLessons: List<StrategyLesson> = listOf(
        StrategyLesson(
            id = "strat-iqp",
            topic = "Pawn Structures",
            title = "Attacking with the Isolated Queen's Pawn",
            subtitle = "Turn the d4 pawn into a launchpad for e5 outposts and kingside attacks",
            fen = "r1bq1rk1/pp2bppp/2n1pn2/8/3P4/2NB1N2/PP3PPP/R1BQR1K1 w - - 0 11",
            orientationWhite = true,
            demonstrationUci = listOf("d3c2", "c8d7", "d1d3", "g7g6", "c1h6", "f8e8", "a2a3"),
            stepNotes = listOf(
                "Starting IQP structure: White has open c- and e-files and controls e5/c5, while Black eyes the d5 blockade square.",
                "Bc2 clears d3 for the Queen to build the classic Bc2 + Qd3 battery targeting h7.",
                "Black develops the light-squared bishop to d7.",
                "Qd3! Immediately threatens kingside pressure on h7 and forces concessions.",
                "Black is forced to weaken the dark squares with ...g6 to blunt the battery.",
                "Bh6! Exploiting the freshly weakened f6/g7/h6 dark squares and hitting the f8 rook.",
                "Black sidesteps with ...Re8.",
                "a3 stops ...Nb4—White retains a fierce middlegame attack while keeping all pieces on the board."
            ),
            takeaways = listOf(
                "With an IQP, avoid trading pieces—your dynamic piece activity compensates for the static endgame weakness.",
                "Build a Bc2 + Qd3 battery to force weakening pawns like ...g6, then invade the dark squares.",
                "Always look for the thematic d4–d5 breakthrough to liquidate the isolated pawn with a tactical blast."
            )
        ),
        StrategyLesson(
            id = "strat-minority-attack",
            topic = "Pawn Structures",
            title = "Carlsbad Minority Attack (b4–b5)",
            subtitle = "Use two queenside pawns to fracture Black's three-pawn majority",
            fen = "r2q1rk1/pp1nbppp/2p1pn2/3p4/3P4/2NBPN2/PPQ2PPP/R4RK1 w - - 0 11",
            orientationWhite = true,
            demonstrationUci = listOf("a1b1", "a7a5", "a2a3", "f8e8", "b2b4", "a5b4", "a3b4", "d7b6", "b4b5"),
            stepNotes = listOf(
                "Classic Queen's Gambit Carlsbad structure: White's a+b pawns vs Black's a+b+c pawns.",
                "Rb1 prepares the queenside march b2–b4–b5 to undermine c6.",
                "Black plays ...a5 trying to slow down White's expansion.",
                "a3 guarantees that b4 can be recaptured cleanly by a pawn.",
                "Black centralizes the rook.",
                "b4! The minority attack begins—threatening b5 to leave Black with a backward c6 pawn.",
                "Black trades on b4.",
                "axb4 opens the a-file for White's rook while keeping the b-pawn rolling.",
                "Black tries to blockade c4.",
                "b5! Mission accomplished: whether Black plays ...cxb5 (isolating d5) or allows bxc6, Black is left with a permanent queenside target."
            ),
            takeaways = listOf(
                "Attack a larger pawn group with fewer pawns to create an isolated or backward target pawn.",
                "Once bxc6 bxc6 happens, double rooks on the c-file and plant a knight on c5.",
                "Keep your kingside rock solid so Black cannot distract you with a counterattack."
            )
        ),
        StrategyLesson(
            id = "strat-outpost",
            topic = "Piece Activity",
            title = "Seizing a Permanent Knight Outpost",
            subtitle = "Anchor an unassailable knight deep in enemy territory",
            fen = "r2q1rk1/pp2bppp/2npbn2/4p3/4P3/2NP1N2/PPP1BPPP/R1BQ1RK1 w - - 0 9",
            orientationWhite = true,
            demonstrationUci = listOf("c1g5", "h7h6", "g5f6", "e7f6", "c3d5", "c6e7", "d5f6", "g7f6"),
            stepNotes = listOf(
                "Notice the d5 square: Black's e-pawn has already moved to e5 and c7 is blocked by the c6 knight.",
                "Bg5 targets the f6 knight—one of the key defenders of the d5 outpost.",
                "Black puts the question to the bishop.",
                "Bxf6! Eliminating a defender of d5 is a classic positional technique.",
                "Black recaptures with the bishop.",
                "Nd5! The knight lands on a dominant central outpost attacking f6 and paralyzing Black's position.",
                "Black tries to challenge the intruder.",
                "Nxf6+! Shattering Black's kingside pawn shelter as a bonus."
            ),
            takeaways = listOf(
                "An outpost is a square in enemy territory that cannot be attacked by an enemy pawn.",
                "Trade off enemy pieces that control your target outpost before jumping in.",
                "A knight anchored on the 5th or 6th rank often rivals a rook in practical strength."
            )
        ),
        StrategyLesson(
            id = "strat-good-knight-bad-bishop",
            topic = "Piece Activity",
            title = "Good Knight vs. Bad Bishop",
            subtitle = "Exploit an enemy bishop trapped behind its own fixed pawns",
            fen = "2b2rk1/pp3ppp/2p1p3/3pP3/3P4/2N2N2/PP3PPP/4R1K1 w - - 0 18",
            orientationWhite = true,
            demonstrationUci = listOf("c3a4", "b7b6", "e1c1", "c8b7", "f3e1", "f8c8", "e1d3"),
            stepNotes = listOf(
                "Look at Black's c8 bishop: its own pawns on d5, e6, and f7 are all on light squares, turning it into a 'tall pawn'.",
                "Na4! Aiming for the c5 outpost and tying Black down to the c6 pawn.",
                "Black tries to stop Nc5, further weakening the dark squares.",
                "Rc1 claims the open c-file and puts direct pressure on c6.",
                "Black's bishop is reduced to passive pawn defense on b7.",
                "Ne1 begins a smooth knight reroute to d3–b4 (or f4).",
                "Black defends c6 with the rook.",
                "Nd3! White's knights glide effortlessly across dark squares while Black's bishop remains entombed."
            ),
            takeaways = listOf(
                "Keep your pawns on the opposite color of your opponent's remaining bishop to lock it in.",
                "Trade off your own 'bad' pieces and keep a nimble knight against a blocked bishop.",
                "Combine pressure on fixed enemy pawns with invading weak squares of the opposite color."
            )
        ),
        StrategyLesson(
            id = "strat-rook-7th",
            topic = "Piece Activity",
            title = "Invading the Seventh Rank",
            subtitle = "Dominate open files first, then paralyze the enemy king on the 7th rank",
            fen = "r5k1/pp3pp1/4p2p/3p4/3P4/4P3/PP3PPP/2R3K1 w - - 0 22",
            orientationWhite = true,
            demonstrationUci = listOf("c1c7", "a8b8", "g1f1", "g8f8", "f1e2"),
            stepNotes = listOf(
                "Equal material, but White owns the only open file (the c-file) while Black's rook sits passively on a8.",
                "Rc7! White's rook immediately invades the 7th rank, attacking b7 and cutting Black's king off on the back rank.",
                "Black is forced into total passivity with ...Rb8 just to defend the b7 pawn.",
                "Kf1 activates White's king freely while Black's rook is chained to defense.",
                "Black tries to bring the king toward the center.",
                "Ke2! With a monster 7th-rank rook and an active king, White dominates every phase of the endgame."
            ),
            takeaways = listOf(
                "Rooks belong on open files first, then on the 7th (or 2nd for Black) rank.",
                "A rook on the 7th simultaneously attacks base pawns and restricts the enemy king to the back rank.",
                "Even sacrificing a pawn to plant a rook on the 7th is frequently worth it."
            )
        ),
        StrategyLesson(
            id = "strat-pawn-chain",
            topic = "Pawn Structures",
            title = "Attacking the Base of a Pawn Chain",
            subtitle = "Nimzowitsch's golden rule: undermine the weakest link supporting the center",
            fen = "rnbqkbnr/pp3ppp/4p3/2ppP3/3P4/2P5/PP3PPP/RNBQKBNR w KQkq - 0 4",
            orientationWhite = true,
            demonstrationUci = listOf("g1f3", "b8c6", "f1e2", "d8b6", "e1g1", "c5d4", "c3d4", "g8e7"),
            stepNotes = listOf(
                "Classic French pawn chain: White's chain runs c3–d4–e5 (base on d4/c3); Black's runs f7–e6–d5 (base on e6).",
                "White reinforces d4 with Nf3.",
                "Black attacks the d4 base immediately with ...Nc6.",
                "White develops calmly.",
                "Black intensifies pressure on d4 with ...Qb6—piling pieces onto the chain's base.",
                "White castles to safety.",
                "Black trades on d4 to eliminate the c3 defender.",
                "White recaptures on d4.",
                "Black prepares ...Nf5 to strike d4 yet again, demonstrating pure pawn-chain strategy."
            ),
            takeaways = listOf(
                "Identify the base of your opponent's pawn chain and hit it with pawns first, then pieces.",
                "Play on the side where your pawn chain points: White attacks on the kingside, Black attacks on the queenside.",
                "Defending the base calmly keeps your space advantage intact."
            )
        ),
        StrategyLesson(
            id = "strat-opposite-castling",
            topic = "King Safety",
            title = "Opposite-Side Castling Pawn Storm",
            subtitle = "Speed is everything: throw your wing pawns forward to rip open the enemy king",
            fen = "r2q1rk1/pp2ppbp/2npbnp1/8/3NP3/2N1BP2/PPPQ2PP/2KR1B1R w - - 0 10",
            orientationWhite = true,
            demonstrationUci = listOf("g2g4", "c6d4", "e3d4", "d8a5", "h2h4", "f8c8", "h4h5"),
            stepNotes = listOf(
                "Classic Sicilian Dragon Yugoslav Attack (White O-O-O vs Black O-O): tempo and opening files beat material!",
                "g4! Launches the kingside pawn storm and grabs space immediately.",
                "Black trades knights in the center to reduce attacking pieces.",
                "Bxd4 centralizes the bishop and aims directly at g7.",
                "Black launches queenside counterplay with ...Qa5 targeting a2 and c3.",
                "h4! Preparing h5 to pry open the h-file directly onto Black's g8 king.",
                "Black swings the rook to the half-open c-file with ...Rfc8.",
                "h5! White hits Black's g6 hook first—opening the h-file for Rh1 and Qh6."
            ),
            takeaways = listOf(
                "In opposite-side castling, push the pawns in front of your own rook—your king is safely on the other wing!",
                "Look for 'hooks' (like Black's g6 pawn) so h4–h5 forces open a file immediately.",
                "Every single tempo matters—avoid unnecessary pawn moves on the side where your own king lives."
            )
        ),
        StrategyLesson(
            id = "strat-prophylaxis",
            topic = "Exchanges & Planning",
            title = "Prophylaxis: Stopping Opponent's Plan First",
            subtitle = "Ask 'What does my opponent want?' before executing your own attack",
            fen = "r1bq1rk1/pp2bppp/2n1pn2/2pp4/3P4/2PBPN2/PP1N1PPP/R1BQ1RK1 w - - 0 8",
            orientationWhite = true,
            demonstrationUci = listOf("d4c5", "e7c5", "e3e4", "d5e4", "d2e4", "f6e4", "d3e4"),
            stepNotes = listOf(
                "Before blindly pushing e4, check Black's threat: ...c4 or ...e5 would cramp White.",
                "dxc5! Prevents Black from locking the queenside with ...c4 and wins a tempo on the e7 bishop.",
                "Black must spend a second tempo recapturing with the bishop.",
                "e4! Now White seizes the center smoothly under ideal circumstances.",
                "Black exchanges in the center.",
                "Nxe4 centralizes the knight with gain of time.",
                "Black trades knights.",
                "Bxe4 leaves White with active bishops and an easy kingside plan."
            ),
            takeaways = listOf(
                "Before every move, ask: 'If it were my opponent's turn again, what would they play?'",
                "Small preventive moves (like h3, a3, or timely central trades) neutralize counterplay before it starts.",
                "Karpov and Petrosian crushed grandmasters by quietly shutting down every active idea first."
            )
        ),
        StrategyLesson(
            id = "strat-simplification",
            topic = "Exchanges & Planning",
            title = "Simplifying When Ahead in Material",
            subtitle = "When ahead, trade pieces cleanly—never trade away your winning pawns!",
            fen = "6k1/pp3ppp/8/3p4/3P4/2R1P3/PP3PPP/2r3K1 w - - 0 30",
            orientationWhite = true,
            demonstrationUci = listOf("c3c1", "g8f8", "c1c7", "f8e8", "c7b7"),
            stepNotes = listOf(
                "Black's rook just walked into c1! Always verify forcing captures and trades first.",
                "Rxc1! Winning the rook eliminates all counterplay immediately.",
                "Black tries to bring the king over.",
                "Rc7! Immediately invades the 7th rank.",
                "Black protects f7.",
                "Rxb7 cleans up the queenside effortlessly."
            ),
            takeaways = listOf(
                "When you hold a decisive material advantage, trade queens and rooks to eliminate opponent tricks.",
                "Avoid trading pawns needlessly when ahead—you need at least one pawn left to promote!",
                "Keep your king active before entering a pure king-and-pawn endgame."
            )
        ),
        StrategyLesson(
            id = "strat-bishop-pair",
            topic = "Piece Activity",
            title = "Unleashing the Two Bishops in Open Positions",
            subtitle = "Open diagonals so your two bishops slice across both wings simultaneously",
            fen = "r2q1rk1/pp2bppp/2n1pn2/3p4/2PP4/2N2N2/PP2BPPP/R1BQ1RK1 w - - 0 10",
            orientationWhite = true,
            demonstrationUci = listOf("c4d5", "f6d5", "c3d5", "e6d5", "c1f4", "e7f6", "a1c1"),
            stepNotes = listOf(
                "Open central lines dramatically increase the range of bishops over knights.",
                "cxd5 opens the c-file and clarifies the center.",
                "Black recaptures with the knight.",
                "Nxd5 trades off a pair of knights, opening diagonals further.",
                "Black is saddled with an isolated d5 pawn.",
                "Bf4 develops with control of the h2–b8 diagonal.",
                "Black activates the bishop.",
                "Rc1 seizes the open file—White's bishops now command the board."
            ),
            takeaways = listOf(
                "Two bishops excel in open positions with pawns on both sides of the board.",
                "If you have the bishop pair, trade knights and open central pawn breaks.",
                "Restrict an opponent's knight by placing pawns where they take away its forward jumps."
            )
        )
    )

    // ==================== 16 VERIFIED TACTICAL & CHECKMATING PUZZLES ====================
    val tacticPuzzles: List<TacticPuzzle> = listOf(
        TacticPuzzle(
            id = "pz-01-backrank",
            motif = "Back-Rank Mate",
            title = "Unprotected Back Rank",
            rating = 900,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hint = "Black's king is trapped behind its own kingside pawns.",
            explanation = "1. Rd8# is immediate checkmate—f7, g7, and h7 seal the Black king's tomb."
        ),
        TacticPuzzle(
            id = "pz-02-deflection-mate",
            motif = "Deflection",
            title = "Queen Sacrifice Deflection",
            rating = 1250,
            fen = "2r3k1/5ppp/8/3Q4/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUci = listOf("d5d8", "c8d8", "d1d8"),
            hint = "Black's c8 rook is overloaded defending d8. Force it off the c-file!",
            explanation = "1. Qd8+! Rxd8 (forced) 2. Rxd8# completes the classic deflection checkmate."
        ),
        TacticPuzzle(
            id = "pz-03-smothered",
            motif = "Smothered Mate",
            title = "Philidor's Legacy",
            rating = 1550,
            fen = "5r1k/6pp/7N/3Q4/8/8/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("d5g8", "f8g8", "h6f7"),
            hint = "Sacrifice your Queen on g8 so Black's own rook traps the king in the corner!",
            explanation = "1. Qg8+! Rxg8 (forced, since Nxg8 is impossible and Kxg8 is illegal due to Nh6) 2. Nf7# is a picture-perfect smothered mate."
        ),
        TacticPuzzle(
            id = "pz-04-anastasia",
            motif = "Mate in 2",
            title = "Anastasia's Mate",
            rating = 1500,
            fen = "5r1k/4Nppp/8/7Q/8/4R3/5PPP/6K1 w - - 0 1",
            solutionUci = listOf("h5h7", "h8h7", "e3h3"),
            hint = "Your e7 knight seals g8 and g6! Rip open the h-file with a Queen sacrifice!",
            explanation = "1. Qxh7+! Kxh7 (forced) 2. Rh3# — Anastasia's Mate seals the king on the h-file!"
        ),
        TacticPuzzle(
            id = "pz-05-arabian",
            motif = "Mate in 1",
            title = "Arabian Checkmate",
            rating = 950,
            fen = "7k/2R5/5N2/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("c7h7"),
            hint = "Your f6 knight guards both h7 and g8—deliver the finishing rook blow!",
            explanation = "1. Rh7# is the textbook Arabian Mate: the knight both protects the rook and seals the king's g8 escape."
        ),
        TacticPuzzle(
            id = "pz-06-royal-fork",
            motif = "Fork",
            title = "Royal Knight Fork",
            rating = 1050,
            fen = "4k3/8/8/5q2/4N3/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("e4d6", "e8d7", "d6f5"),
            hint = "Find the square where your knight checks Black's King and attacks the Queen at the same time!",
            explanation = "1. Nd6+! forks the King on e8 and Queen on f5, winning the Queen cleanly on the next move."
        ),
        TacticPuzzle(
            id = "pz-07-family-fork",
            motif = "Fork",
            title = "Classical f7 Fork",
            rating = 1150,
            fen = "r1bqk2r/pppp1ppp/2n2n2/2b1N3/2B1P3/8/PPPP1PPP/RNBQK2R w KQkq - 0 5",
            solutionUci = listOf("e5f7", "d8e7", "f7h8"),
            hint = "Both your knight and bishop aim at f7—jump in to fork Queen and Rook!",
            explanation = "1. Nxf7! (protected by Bc4) forks Black's Queen and h8 Rook, winning material and wrecking castling."
        ),
        TacticPuzzle(
            id = "pz-08-absolute-pin",
            motif = "Pin",
            title = "Diagonal Queen Pin",
            rating = 1100,
            fen = "6k1/5qpp/8/8/8/1P6/4BPPP/6K1 w - - 0 1",
            solutionUci = listOf("e2c4", "f7c4", "b3c4"),
            hint = "Black's Queen and King share the a2–g8 diagonal! Use your pawn-protected square on c4.",
            explanation = "1. Bc4! pins the Black Queen straight to the g8 King; after 1...Qxc4 2. bxc4 White wins a whole Queen for a Bishop."
        ),
        TacticPuzzle(
            id = "pz-09-rook-skewer",
            motif = "Skewer",
            title = "7th-Rank Rook Skewer",
            rating = 1050,
            fen = "8/4k2q/8/8/8/8/6PP/R5K1 w - - 0 1",
            solutionUci = listOf("a1a7", "e7f6", "a7h7"),
            hint = "Black's King and Queen are lined up on the 7th rank!",
            explanation = "1. Ra7+! skewers Black's King to the h7 Queen—once the King steps away, 2. Rxh7 wins the Queen."
        ),
        TacticPuzzle(
            id = "pz-10-discovered-check",
            motif = "Discovered Attack",
            title = "Double-Check Queen Snatch",
            rating = 1350,
            fen = "4k3/8/8/8/q3B3/8/6PP/4R1K1 w - - 0 1",
            solutionUci = listOf("e4c6", "e8f7", "c6a4"),
            hint = "Move your e4 bishop so it attacks Black's Queen while unleashing a discovered check from Re1!",
            explanation = "1. Bc6+! is a devastating double check that simultaneously attacks the Queen on a4—Black has no time to save it."
        ),
        TacticPuzzle(
            id = "pz-11-opera-mate",
            motif = "Mate in 2",
            title = "Morphy's Opera Game Finale",
            rating = 1300,
            fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 0 16",
            solutionUci = listOf("b3b8", "d7b8", "d1d8"),
            hint = "Sacrifice your Queen on b8 to drag the d7 knight off the d-file!",
            explanation = "1. Qb8+! Nxb8 2. Rd8# — Paul Morphy's immortal 1858 Opera House checkmate."
        ),
        TacticPuzzle(
            id = "pz-12-bodens-mate",
            motif = "Mate in 2",
            title = "Boden's Criss-Cross Mate",
            rating = 1450,
            fen = "2kr4/pp1p1ppp/2p5/8/5B2/2Q5/PPP2PPP/2K2B1R w - - 0 1",
            solutionUci = listOf("c3c6", "b7c6", "f1a6"),
            hint = "Tear open the a6–c8 diagonal with a stunning Queen sacrifice on c6!",
            explanation = "1. Qxc6+! bxc6 (forced) 2. Ba6# delivers the famous criss-cross Boden's Checkmate!"
        ),
        TacticPuzzle(
            id = "pz-13-promotion-mate",
            motif = "Promotion",
            title = "Capture & Promote Checkmate",
            rating = 1000,
            fen = "2r3k1/1P3ppp/8/8/8/8/5PPP/2R3K1 w - - 0 1",
            solutionUci = listOf("b7c8q"),
            hint = "Your b7 pawn can capture on c8 and promote with lethal force!",
            explanation = "1. bxc8=Q# captures the defending rook and delivers instant back-rank checkmate!"
        ),
        TacticPuzzle(
            id = "pz-14-underpromotion",
            motif = "Promotion",
            title = "Knight Underpromotion Fork",
            rating = 1600,
            fen = "8/2k1P1q1/8/8/8/8/6PP/6K1 w - - 0 1",
            solutionUci = listOf("e7e8n", "c7d7", "e8g7"),
            hint = "Don't promote to a Queen! Promote to a piece that forks King and Queen with check!",
            explanation = "1. e8=N+! (Knight underpromotion) forks the Black King on c7 and Queen on g7, winning the Queen!"
        ),
        TacticPuzzle(
            id = "pz-15-legals-mate",
            motif = "Mate in 2",
            title = "Légal's Mate",
            rating = 1400,
            fen = "r2qkb1r/ppp2ppp/2np4/4N3/2B1P3/2N5/PPPP1PPP/R1BbK2R w KQkq - 0 6",
            solutionUci = listOf("c4f7", "e8e7", "c3d5"),
            hint = "Black got greedy taking your Queen! Strike f7 with check first.",
            explanation = "1. Bxf7+! Ke7 2. Nd5# — Légal's Trap punishes greedy queen grabs with a three-minor-piece checkmate."
        ),
        TacticPuzzle(
            id = "pz-16-pin-backrank",
            motif = "Deflection",
            title = "Pinned Rook Back-Rank Mate",
            rating = 1400,
            fen = "5rk1/5ppp/8/7Q/2B5/8/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("h5f7", "f8f7", "e1e8"),
            hint = "Your c4 bishop pins f7 to the g8 king! Sacrifice the Queen on f7 to leave the back rank defenseless.",
            explanation = "1. Qxf7+! Rxf7 (forced, since Kh8 allows Qxf8#) 2. Re8# — the f7 rook is pinned to the king and cannot block!"
        )
    )

    // ==================== 10 VERIFIED ENDGAME DRILLS (PLAYABLE VS STOCKFISH 19) ====================
    val endgameDrills: List<EndgameDrill> = listOf(
        EndgameDrill(
            id = "eg-opposition-win",
            category = "Pawn Endgames",
            title = "King & Pawn: Key Squares & Opposition",
            goal = EndgameGoal.WIN,
            difficulty = "Beginner",
            fen = "4k3/8/8/8/4P3/4K3/8/8 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Lead with your KING ahead of the pawn! Reach the key squares (d6, e6, f6) and seize direct opposition before pushing the e-pawn.",
            checklist = listOf(
                "Advance Kf4/Kd4–e5 to get your king in front of the pawn.",
                "Never push the pawn to the 6th rank with check unless your king controls the promotion square.",
                "Use direct opposition to shoulder Black's king aside and escort the pawn home."
            )
        ),
        EndgameDrill(
            id = "eg-lucena",
            category = "Rook Endgames",
            title = "The Lucena Position (Building a Bridge)",
            goal = EndgameGoal.WIN,
            difficulty = "Intermediate",
            fen = "1K1k4/1P6/8/8/8/8/r7/2R5 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Cut off the Black king by one file (Rd1+ or Rc4), then lift your rook to the 4th rank so you can shield your king from vertical checks—'building the bridge'.",
            checklist = listOf(
                "Keep Black's king cut off from the promotion square.",
                "Lift your rook to the 4th rank (Rc4/Rd4) before stepping your king out.",
                "When Black checks from behind, step toward the rook and block the check on the 4th rank!"
            )
        ),
        EndgameDrill(
            id = "eg-philidor",
            category = "Rook Endgames",
            title = "The Philidor Position (3rd-Rank Fortress)",
            goal = EndgameGoal.DRAW,
            difficulty = "Intermediate",
            fen = "4k3/R7/8/4PK2/8/8/r7/8 b - - 0 1",
            playerIsWhite = false,
            keyIdea = "Keep your rook patiently on the 6th rank (...Ra6!) to stop White's king from advancing. The instant White pushes e6, drop your rook to the 1st rank (...Ra1!) and check relentlessly from behind.",
            checklist = listOf(
                "Play ...Ra6! immediately to keep White's king off the 6th rank.",
                "Wait passively along the 6th rank until White pushes e6.",
                "Once e6 is played, drop to ...Ra1 and check relentlessly from behind!"
            )
        ),
        EndgameDrill(
            id = "eg-queen-vs-7th-pawn",
            category = "Queen Endgames",
            title = "Queen vs. 7th-Rank Center Pawn",
            goal = EndgameGoal.WIN,
            difficulty = "Intermediate",
            fen = "8/8/8/8/2Q5/8/4pk2/3K4 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Force the enemy king directly IN FRONT of its own pawn (e1!) with checks and pins—then use that free tempo to march your own king closer!",
            checklist = listOf(
                "Give checks to drive Black's king onto e1, blocking the pawn.",
                "Each time Black's king steps onto e1, bring your king one square closer.",
                "Once your king arrives near e2, win the pawn cleanly and deliver checkmate."
            )
        ),
        EndgameDrill(
            id = "eg-outside-passer",
            category = "Pawn Endgames",
            title = "Outside Passed Pawn Decoy",
            goal = EndgameGoal.WIN,
            difficulty = "Beginner",
            fen = "8/4kppp/8/1P6/8/5PPP/5K2/8 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Your b-pawn is a decoy! Push it to pull Black's king far away to the queenside, then march your own king straight into Black's kingside pawns.",
            checklist = listOf(
                "Push the outside b-pawn to force Black's king away from the kingside.",
                "While Black captures the b-pawn, march your king straight into f7/g7/h7.",
                "Create and promote a kingside passed pawn cleanly."
            )
        ),
        EndgameDrill(
            id = "eg-rook-checkmate",
            category = "Basic Checkmates",
            title = "King & Rook Checkmate",
            goal = EndgameGoal.WIN,
            difficulty = "Beginner",
            fen = "8/8/4k3/8/8/8/R7/4K3 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Use the 'shrinking box' method: cut off Black's king with your rook, bring your king up to take opposition, and push the enemy king rank by rank to the edge.",
            checklist = listOf(
                "Cut off the enemy king along a rank or file with your rook.",
                "Approach with your king until you face Black's king in opposition.",
                "Give a check with your rook to force Black onto the next rank back—watch out for stalemate!"
            )
        ),
        EndgameDrill(
            id = "eg-queen-checkmate",
            category = "Basic Checkmates",
            title = "King & Queen Checkmate",
            goal = EndgameGoal.WIN,
            difficulty = "Beginner",
            fen = "8/8/8/4k3/8/8/3Q4/4K3 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Place your queen a knight's move away from the enemy king to herd it effortlessly into a corner, then bring your king in for the finishing mate.",
            checklist = listOf(
                "Mirror the enemy king a knight's jump away with your Queen.",
                "Stop boxing once Black's king reaches the edge—leave 2 squares so you don't stalemate!",
                "Bring your King within two squares and deliver mate right beside the enemy King."
            )
        ),
        EndgameDrill(
            id = "eg-two-bishops-mate",
            category = "Basic Checkmates",
            title = "Two Bishops Checkmate",
            goal = EndgameGoal.WIN,
            difficulty = "Advanced",
            fen = "8/8/8/4k3/8/8/2BB4/4K3 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Place your bishops side by side to slice the board in half, march your king up to help drive the enemy king to an edge, then herd it into a corner.",
            checklist = listOf(
                "Centralize both bishops on adjacent diagonals to build a barrier.",
                "Advance your king aggressively to restrict Black's escape squares.",
                "Drive Black's king to the edge, then seal the corner—never allow stalemate!"
            )
        ),
        EndgameDrill(
            id = "eg-protected-passer",
            category = "Pawn Endgames",
            title = "Protected Passed Pawn Technique",
            goal = EndgameGoal.WIN,
            difficulty = "Intermediate",
            fen = "8/6k1/5p2/4pP2/4P1K1/8/8/8 w - - 0 1",
            playerIsWhite = true,
            keyIdea = "Your protected f5 pawn permanently ties down Black's king to the kingside—now march your own king to invade and force zugzwang!",
            checklist = listOf(
                "Keep your f5 pawn protected—Black's king can never leave the square of the pawn.",
                "Use king maneuvering to penetrate Black's position and win the f6/e5 pawns.",
                "Promote once Black's king is forced into zugzwang."
            )
        ),
        EndgameDrill(
            id = "eg-opposite-bishops-draw",
            category = "Minor Piece",
            title = "Opposite-Colored Bishops Fortress",
            goal = EndgameGoal.DRAW,
            difficulty = "Intermediate",
            fen = "8/5k2/4p3/4P3/3B1P2/5K2/2b5/8 b - - 0 1",
            playerIsWhite = false,
            keyIdea = "Even two pawns down, opposite-colored bishops are famously drawish! Put your bishop on the long diagonal watching e5/f4/f5 and keep your king firmly blockading on dark squares.",
            checklist = listOf(
                "Plant your dark-squared bishop on a diagonal controlling the blockade squares.",
                "Keep your king anchored on dark squares (like f5/e6/g6) where White's light-squared bishop can never touch it!",
                "Never trade your bishop and never allow White's pawns to advance safely past the blockade."
            )
        )
    )
}
