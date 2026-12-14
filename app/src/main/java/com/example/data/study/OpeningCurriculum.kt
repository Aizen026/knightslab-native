package com.example.data.study

import com.example.model.OpeningLine
import com.example.model.OpeningSide

/**
 * Curated offline encyclopedia of 22 foundational White openings and Black defenses
 * with verified UCI main lines, move-by-move coaching notes, strategic plans, and traps.
 */
object OpeningCurriculum {

    val allOpenings: List<OpeningLine> = listOf(
        // ==================== WHITE OPENINGS ====================
        OpeningLine(
            id = "op-italian-giuoco",
            eco = "C50",
            name = "Italian Game",
            variation = "Giuoco Piano",
            side = OpeningSide.WHITE,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "c2c3", "g8f6", "d2d3", "d7d6", "e1g1", "e8g8"),
            summary = "One of chess's oldest and most reliable classical openings. White develops rapidly, eyes the sensitive f7 square, and builds a flexible central pawn duo with c3 and d3/d4.",
            keyPlans = listOf(
                "Reroute Nb1–d2–f1–g3 to target the kingside dark squares (f5).",
                "Prepare a well-timed d3–d4 break when Black's pieces are uncoordinated.",
                "Retreat the c4 bishop via b3–c2 after ...a6/...a5 so it stays active."
            ),
            commonTraps = listOf(
                "Avoid rushing Ng5 before Black commits ...Nf6, or ...Qxg5/h6 loses tempo.",
                "Watch for Black's ...Na5 hitting the c4 bishop—prepare Bb3 or a4."
            ),
            moveNotes = mapOf(
                1 to "Claim the center immediately and open diagonals for Queen and Bishop.",
                5 to "Target f7—the weakest square in Black's camp before castling.",
                7 to "Prepare a safe retreat square (b3/c2) for the bishop and support d2–d4.",
                9 to "Giuoco Pianissimo: solid central control before launching the queenside Knight maneuver."
            )
        ),
        OpeningLine(
            id = "op-ruy-lopez",
            eco = "C60",
            name = "Ruy Lopez (Spanish)",
            variation = "Morphy Defense",
            side = OpeningSide.WHITE,
            difficulty = "Intermediate",
            uciMoves = listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6", "b5a4", "g8f6", "e1g1", "f8e7", "f1e1", "b7b5", "a4b3", "d7d6", "c2c3", "e8g8"),
            summary = "The ultimate test of classical chess. White applies long-term pressure on e5 via the c6 knight, castles quickly, and constructs a formidable center with c3 and d4.",
            keyPlans = listOf(
                "Defend e4 with Re1 so Bxc6 and Nxe5 becomes a real positional threat.",
                "Execute c2–c3 and d2–d4 to seize full central space.",
                "Transfer Nb1–d2–f1–g3 (or e3) to dominate the kingside."
            ),
            commonTraps = listOf(
                "Noah's Ark Trap: Never let your light-squared bishop get trapped on b3 after ...d6, ...b5, ...c5, ...c4.",
                "In the Open Variation (...Nxe4), answer with 6. d4! rather than passively defending."
            ),
            moveNotes = mapOf(
                5 to "Pressure the defender of e5 without committing to immediate exchanges.",
                9 to "Castle first—Black cannot safely capture e4 without falling behind in development.",
                11 to "Overprotect e4 and clear f1 for the classic Spanish knight tour."
            )
        ),
        OpeningLine(
            id = "op-queens-gambit",
            eco = "D06",
            name = "Queen's Gambit",
            variation = "Declined (Orthodox)",
            side = OpeningSide.WHITE,
            difficulty = "Beginner",
            uciMoves = listOf("d2d4", "d7d5", "c2c4", "e7e6", "b1c3", "g8f6", "c1g5", "f8e7", "e2e3", "e8g8", "g1f3", "b8d7"),
            summary = "White offers the c4 wing pawn to deflect Black's d5 pawn and establish a commanding central majority. A cornerstone of positional mastery.",
            keyPlans = listOf(
                "Use the Carlsbad Exchange (cxd5 exd5) to launch a queenside minority attack with b4–b5.",
                "Keep Black's light-squared bishop hemmed in behind the e6 pawn.",
                "Control the e5 square and open the c-file with Rc1."
            ),
            commonTraps = listOf(
                "Elephant Trap: After cxd5 exd5 Nxd5? Black plays ...Nxd5 Bxe7 Qxe7?—actually ...Nxd5 Bxd8 Bb4+! winning the queen.",
                "Always play e3 before Nf3 if you want to avoid sharp ...dxc4 lines."
            ),
            moveNotes = mapOf(
                3 to "Challenge Black's d5 anchor with a flank pawn—Black cannot hold c4 for free.",
                7 to "Pin the f6 knight and indirectly increase pressure on d5."
            )
        ),
        OpeningLine(
            id = "op-london-system",
            eco = "D00",
            name = "London System",
            variation = "Classical Pyramid",
            side = OpeningSide.WHITE,
            difficulty = "Beginner",
            uciMoves = listOf("d2d4", "d7d5", "c1f4", "g8f6", "e2e3", "e7e6", "g1f3", "c7c5", "c2c3", "b8c6", "b1d2", "f8d6", "f4g3"),
            summary = "A rock-solid, universal system for White. Developing Bf4 before e3 gives a resilient pawn triangle (c3–d4–e3) and clear attacking plans on the kingside.",
            keyPlans = listOf(
                "Plant a knight on the e5 outpost supported by d4 and f4.",
                "Retreat Bf4 to g3 after ...Bd6 so ...Bxg3 hxg3 opens the h-file for the rook.",
                "Meet ...Qb6 by protecting b2 with Qb3 (or Qc2/Rb1)."
            ),
            commonTraps = listOf(
                "Don't play on autopilot against ...c5 and ...Qb6—check b2 before moving the c1 bishop away carelessly.",
                "Avoid locking your own dark-squared bishop behind an early e3."
            ),
            moveNotes = mapOf(
                3 to "Develop the dark-squared bishop outside the pawn chain before playing e3.",
                9 to "Complete the unbreakable London pyramid supporting d4.",
                13 to "Inviting ...Bxg3 hxg3 activates White's rook on the open h-file."
            )
        ),
        OpeningLine(
            id = "op-catalan",
            eco = "E00",
            name = "Catalan Opening",
            variation = "Closed Fianchetto",
            side = OpeningSide.WHITE,
            difficulty = "Advanced",
            uciMoves = listOf("d2d4", "g8f6", "c2c4", "e7e6", "g2g3", "d7d5", "f1g2", "f8e7", "g1f3", "e8g8", "e1g1", "d5c4"),
            summary = "Combines the Queen's Gambit with a kingside fianchetto. The g2 bishop slices across the entire board, exerting relentless positional pressure on Black's queenside.",
            keyPlans = listOf(
                "Regain the c4 pawn on your terms with Qc2 or Ne5 without losing initiative.",
                "Keep the long a8–h1 diagonal unobstructed for the monster g2 bishop.",
                "Target Black's queenside light squares (b7, c6) with Qa4/Qc2 and Rd1."
            ),
            commonTraps = listOf(
                "If Black tries to cling to c4 with ...b5, undermine the chain immediately with a4! or Ne5!"
            ),
            moveNotes = mapOf(
                5 to "Prepare the signature Catalan bishop on g2.",
                12 to "Open Catalan: Black takes c4, conceding the long diagonal in exchange for temporary material."
            )
        ),
        OpeningLine(
            id = "op-english",
            eco = "A20",
            name = "English Opening",
            variation = "Reversed Sicilian",
            side = OpeningSide.WHITE,
            difficulty = "Intermediate",
            uciMoves = listOf("c2c4", "e7e5", "b1c3", "g8f6", "g2g3", "d7d5", "c4d5", "f6d5", "f1g2", "d5b6", "g1f3", "b8c6", "e1g1"),
            summary = "A hypermodern flank opening that fights for the d5 square from move one. Against 1...e5, White plays a Sicilian Defense with an extra tempo!",
            keyPlans = listOf(
                "Dominate the light squares with Bg2, Nc3, and a queenside advance (b4–b5).",
                "Use the half-open c-file with Rc1 and Ne4–c5.",
                "Keep the center flexible until Black commits their pawn structure."
            ),
            commonTraps = listOf(
                "Against 1...e5 2. Nc3 Nf6 3. Nf3 Nc6, watch out for ...e4 if you delay d3/g3."
            ),
            moveNotes = mapOf(
                1 to "Control d5 from the flank and keep options open to transpose to 1.d4 or stay hypermodern.",
                9 to "The fianchettoed bishop immediately hits d5 and b7."
            )
        ),
        OpeningLine(
            id = "op-scotch",
            eco = "C45",
            name = "Scotch Game",
            variation = "Classical Open Center",
            side = OpeningSide.WHITE,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "e7e5", "g1f3", "b8c6", "d2d4", "e5d4", "f3d4", "g8f6", "d4c6", "b7c6", "e4e5", "d8e7", "d1e2", "f6d5"),
            summary = "Garry Kasparov's favorite weapon against 1...e5. White immediately blasts open the center on move 3, bypassing heavy Spanish and Italian theory.",
            keyPlans = listOf(
                "Damage Black's queenside pawns with Nxc6 bxc6 and push e4–e5 to gain space.",
                "Fianchetto or deploy pieces rapidly to attack the slightly cramped Black camp.",
                "Play c2–c4 to kick the d5 knight and seize central squares."
            ),
            commonTraps = listOf(
                "After 4...Bc5 5. Be3 Qf6 6. c3, protect the d4 knight before grabbing pawns."
            ),
            moveNotes = mapOf(
                5 to "Immediate central strike—Black is practically forced to surrender the e5 outpost.",
                11 to "Drive the knight away and gain a lasting space advantage on the kingside."
            )
        ),
        OpeningLine(
            id = "op-vienna-gambit",
            eco = "C25",
            name = "Vienna Game",
            variation = "Vienna Gambit",
            side = OpeningSide.WHITE,
            difficulty = "Intermediate",
            uciMoves = listOf("e2e4", "e7e5", "b1c3", "g8f6", "f2f4", "d7d5", "f4e5", "f6e4", "g1f3", "f8e7", "d2d4", "e8g8"),
            summary = "A dynamic, aggressive alternative to 2.Nf3. By delaying Nf3, White keeps the f2–f4 gambit ready to blow open the f-file and overrun passive defenses.",
            keyPlans = listOf(
                "Build a massive central pawn mass and open the f-file for castled rooks.",
                "Meet the mistake 3...exf4? with 4. e5! chasing Black's knight all the way back to g8.",
                "Develop Bd3 and O-O to pile pressure onto h7 and f7."
            ),
            commonTraps = listOf(
                "If Black plays 3...exf4? 4. e5 Qe7 5. Qe2 Ng8 6. Nf3, White wins overwhelming development.",
                "Remember 2...Nc6 3. Bc4 is safer than 3. f4 against ...Qh4+."
            ),
            moveNotes = mapOf(
                5 to "The Vienna Gambit: if Black takes 3...exf4?, 4. e5! traps the knight into retreating to g8!",
                6 to "Black's best response: striking back in the center immediately."
            )
        ),
        OpeningLine(
            id = "op-kings-gambit",
            eco = "C30",
            name = "King's Gambit",
            variation = "Accepted (Classical)",
            side = OpeningSide.WHITE,
            difficulty = "Advanced",
            uciMoves = listOf("e2e4", "e7e5", "f2f4", "e5f4", "g1f3", "g7g5", "f1c4", "g5g4", "e1g1"),
            summary = "Romantic chess at its sharpest! White sacrifices the f-pawn on move 2 to deflect Black's center, seize open lines, and launch a ferocious kingside attack.",
            keyPlans = listOf(
                "Build an imposing d4 + e4 center after removing Black's e5 pawn.",
                "Use the half-open f-file with O-O and Bxf4 to assault f7.",
                "In the Muzio Gambit (5. O-O gxf3 6. Qxf3), sacrifice a full knight for an unstoppable attack on f7!"
            ),
            commonTraps = listOf(
                "Play 3. Nf3 (not 3. Bc4? Qh4+!) to stop Black's annoying queen check on h4."
            ),
            moveNotes = mapOf(
                3 to "Offer the f-pawn to rip open the f-file and dominate the center.",
                9 to "The legendary Muzio Gambit: White leaves the f3 knight en prise to storm down the f-file!"
            )
        ),
        OpeningLine(
            id = "op-fried-liver",
            eco = "C57",
            name = "Two Knights Attack",
            variation = "Knight Attack (Ng5)",
            side = OpeningSide.WHITE,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "f3g5", "d7d5", "e4d5", "c6a5", "c4b5", "c7c6", "d5c6", "b7c6"),
            summary = "A razor-sharp tactical attack targeting f7 on move 4. If Black slips with 5...Nxd5?, White unleashes the famous 6. Nxf7! Fried Liver sacrifice.",
            keyPlans = listOf(
                "Against 5...Nxd5? play 6. Nxf7! Kxf7 7. Qf3+ Ke6 8. Nc3 to drag Black's king into the center.",
                "Against the sound 5...Na5, keep the extra pawn safely with Bb5+ and Be2/Bd3.",
                "Watch out for the Traxler Counterattack (4...Bc5!?), where 5. Bxf7+! is safest."
            ),
            commonTraps = listOf(
                "In the Traxler (4...Bc5), taking 5. Nxf7? runs into 5...Bxf2+! 6. Kxf2 Nxe4+—take with the bishop (5. Bxf7+) instead!"
            ),
            moveNotes = mapOf(
                7 to "Immediate double attack on f7! Black must block the bishop's diagonal with ...d5.",
                10 to "Polerio Defense—Black's soundest response, giving up a pawn for rapid counterplay."
            )
        ),

        // ==================== BLACK DEFENSES ====================
        OpeningLine(
            id = "def-sicilian-najdorf",
            eco = "B90",
            name = "Sicilian Defense",
            variation = "Najdorf Variation",
            side = OpeningSide.BLACK,
            difficulty = "Advanced",
            uciMoves = listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "a7a6", "c1e3", "e7e5", "d4b3", "c8e6"),
            summary = "Bobby Fischer and Garry Kasparov's flagship fighting defense. 5...a6 denies White the b5 square while preparing ...e5 or ...e6 and a ferocious queenside counterattack.",
            keyPlans = listOf(
                "Control b5 with ...a6, then expand with ...b5, ...Bb7, and ...Rc8 down the half-open c-file.",
                "Counter White's kingside attack with the classic ...Rxc3 exchange sacrifice on c3.",
                "Fight for the d5 square or break cleanly with ...d6–d5."
            ),
            commonTraps = listOf(
                "Be alert to sacrifices on e6 or d5 if your king stays stuck in the center too long."
            ),
            moveNotes = mapOf(
                2 to "Asymmetrical fight from move 1: trade a flank c-pawn for White's central d-pawn.",
                10 to "The signature Najdorf move: stops Bb5/Nb5 and prepares queenside expansion with ...b5.",
                12 to "Claim central space and drive the d4 knight away—accepting a d5 hole in exchange for dynamic activity."
            )
        ),
        OpeningLine(
            id = "def-sicilian-dragon",
            eco = "B70",
            name = "Sicilian Defense",
            variation = "Dragon Variation",
            side = OpeningSide.BLACK,
            difficulty = "Intermediate",
            uciMoves = listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "g7g6", "c1e3", "f8g7", "f2f3", "e8g8", "d1d2", "b8c6"),
            summary = "Black fianchettoes the dark-squared bishop on g7, creating a fire-breathing monster along the a1–h8 diagonal. Leads to thrilling opposite-side castling races.",
            keyPlans = listOf(
                "Unleash the g7 bishop and c8 rook directly against White's queenside castled king.",
                "Use ...Nc6–e5–c4 and the thematic ...Rxc3! sacrifice to shatter White's king shelter.",
                "Meet h4–h5 with timely central counterplay (...d5!) or ...h5."
            ),
            commonTraps = listOf(
                "Never play 6...Bg7? before checking if 6. Bg5/Bc4 allows e5—here 5...g6 prepares ...Bg7 safely."
            ),
            moveNotes = mapOf(
                10 to "Prepare to unleash the Dragon bishop on g7.",
                14 to "Castle into the Yugoslav Attack—now it's a pure speed race on opposite flanks!"
            )
        ),
        OpeningLine(
            id = "def-french-advance",
            eco = "C00",
            name = "French Defense",
            variation = "Advance Variation",
            side = OpeningSide.BLACK,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "e7e6", "d2d4", "d7d5", "e4e5", "c7c5", "c2c3", "b8c6", "g1f3", "d8b6", "f1e2", "c5d4", "c3d4", "g8h6"),
            summary = "A resilient, counterattacking defense against 1.e4. Black accepts a slightly cramped light-squared bishop in order to systematically demolish White's d4 pawn chain.",
            keyPlans = listOf(
                "Attack the base of White's pawn chain immediately with ...c5, ...Nc6, ...Qb6, and ...Nh6–f5.",
                "Pile pressure onto d4 until White cracks or trades into a favorable endgame.",
                "Undermine e5 later with ...f7–f6 once your pieces are coordinated."
            ),
            commonTraps = listOf(
                "Milner-Barry Trap: After ...Qb6 Bd3 cxd4 cxd4 Bd7 O-O Nxd4? Nxd4 Qxd4, Black loses the queen to Bb5+!—always check the b5 diagonal before taking d4."
            ),
            moveNotes = mapOf(
                6 to "Immediate strike at the d4 base of White's pawn chain.",
                10 to "Add a third attacker to d4 while eyeing b2.",
                14 to "Reroute ...Nh6–f5 to hit d4 yet again!"
            )
        ),
        OpeningLine(
            id = "def-caro-kann",
            eco = "B12",
            name = "Caro-Kann Defense",
            variation = "Advance Variation",
            side = OpeningSide.BLACK,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "c7c6", "d2d4", "d7d5", "e4e5", "c8f5", "g1f3", "e7e6", "f1e2", "c6c5", "e1g1", "b8c6"),
            summary = "The ultimate solid, low-risk defense against 1.e4. Unlike the French, Black gets the light-squared bishop cleanly outside the pawn chain on f5 before playing ...e6.",
            keyPlans = listOf(
                "Develop ...Bf5 before ...e6 so you have zero bad bishops.",
                "Break against White's center with ...c5 and ...Nc6.",
                "Enjoy a healthier endgame pawn structure whenever pieces get traded."
            ),
            commonTraps = listOf(
                "Avoid the smothered mate trap: 1.e4 c6 2.d4 d5 3.Nc3 dxe4 4.Nxe4 Nd7 5.Qe2 Ngf6?? 6.Nd6#!"
            ),
            moveNotes = mapOf(
                2 to "Prepare ...d5 without blocking the c8 bishop.",
                6 to "The point of the Caro-Kann: get the light-squared bishop outside before closing the door with ...e6."
            )
        ),
        OpeningLine(
            id = "def-kings-indian",
            eco = "E60",
            name = "King's Indian Defense",
            variation = "Classical Mar del Plata",
            side = OpeningSide.BLACK,
            difficulty = "Advanced",
            uciMoves = listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "f8g7", "e2e4", "d7d6", "g1f3", "e8g8", "f1e2", "e7e5", "e1g1", "b8c6", "d4d5", "c6e7"),
            summary = "Hypermodern dynamite! Black lets White construct a huge pawn center, then locks it with ...e5 and launches a relentless kingside pawn storm (...f5, ...g5, ...Rf6, ...Ng6).",
            keyPlans = listOf(
                "After d4–d5, retreat the knight (...Ne7 or ...Nd7) and slam ...f7–f5!",
                "Follow up with ...f4, ...g5–g4, ...Ng6, and ...Rf7–g7 to checkmate White's king.",
                "Race against White's queenside c4–c5 breakthrough—never play passively."
            ),
            commonTraps = listOf(
                "Never allow White to trade queens on d8 with dxe5 dxe5 Qxd8 Rxd8 Nxe5? (actually ...Nxe4 saves it, but keep e5 defended!)."
            ),
            moveNotes = mapOf(
                12 to "Strike the center! Once White pushes d5, the center locks and Black's kingside attack begins.",
                16 to "Clear the f-file and head to g6/f4 to support the ...f5 pawn storm."
            )
        ),
        OpeningLine(
            id = "def-nimzo-indian",
            eco = "E20",
            name = "Nimzo-Indian Defense",
            variation = "Rubinstein Setup",
            side = OpeningSide.BLACK,
            difficulty = "Intermediate",
            uciMoves = listOf("d2d4", "g8f6", "c2c4", "e7e6", "b1c3", "f8b4", "e2e3", "e8g8", "f1d3", "d7d5", "g1f3", "c7c5"),
            summary = "Widely regarded as Black's most respected defense against 1.d4. By pinning the c3 knight immediately with ...Bb4, Black fights for e4 with pieces and threatens doubled c-pawns.",
            keyPlans = listOf(
                "Control the e4 square so White cannot build a free pawn center.",
                "Trade ...Bxc3+ at the right moment to saddle White with static doubled c-pawns, then blockade c4.",
                "Strike the center quickly with ...d5 and ...c5."
            ),
            commonTraps = listOf(
                "Don't trade ...Bxc3+ without reason if White can smoothly recapture without weakness—keep the tension until a3 forces your hand."
            ),
            moveNotes = mapOf(
                6 to "Pin the knight immediately, taking control of e4 without committing a central pawn.",
                12 to "Counterattack White's center cleanly after completing kingside safety."
            )
        ),
        OpeningLine(
            id = "def-grunfeld",
            eco = "D80",
            name = "Grünfeld Defense",
            variation = "Exchange Variation",
            side = OpeningSide.BLACK,
            difficulty = "Advanced",
            uciMoves = listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "d7d5", "c4d5", "f6d5", "e2e4", "d5c3", "b2c3", "f8g7", "g1f3", "c7c5"),
            summary = "Pure hypermodern counterattack! Black hands White a broad c3–d4–e4 center, then tears it apart with ...Bg7, ...c5, ...Nc6, and ...Bg4.",
            keyPlans = listOf(
                "Keep maximum pressure on d4 with ...Bg7, ...c5, ...Nc6, and ...Qa5/Bg4.",
                "Create a queenside passed a-pawn in the endgame once the center simplifies.",
                "Trade down into endgames where Black's queenside 2-vs-1 majority shines."
            ),
            commonTraps = listOf(
                "In the Russian System (Qb3), defend d5 carefully—don't blunder the b7 pawn without compensation."
            ),
            moveNotes = mapOf(
                6 to "The hallmark Grünfeld move: immediately challenge White's center before castling.",
                14 to "Attack d4 straight away while the g7 bishop X-rays the entire diagonal."
            )
        ),
        OpeningLine(
            id = "def-slav",
            eco = "D10",
            name = "Slav Defense",
            variation = "Main Line",
            side = OpeningSide.BLACK,
            difficulty = "Beginner",
            uciMoves = listOf("d2d4", "d7d5", "c2c4", "c7c6", "g1f3", "g8f6", "b1c3", "d5c4", "a2a4", "c8f5"),
            summary = "One of the sturdier siblings of the Queen's Gambit Declined. Supporting d5 with ...c6 keeps Black's light-squared bishop free to develop actively to f5.",
            keyPlans = listOf(
                "Take ...dxc4 at the right moment and bring the bishop out to f5 before playing ...e6.",
                "Use ...Bb4 and ...Na6/Nbd7 to fight for the e4 square.",
                "Maintain a rock-solid pawn structure with zero structural weaknesses."
            ),
            commonTraps = listOf(
                "Watch out for 4. e3 Bf5? 5. cxd5 cxd5 6. Qb3! hitting b7—always check Qb3 before moving the c8 bishop early."
            ),
            moveNotes = mapOf(
                4 to "Reinforce d5 without blocking the c8–h3 diagonal.",
                10 to "Develop the bishop actively before locking in ...e6."
            )
        ),
        OpeningLine(
            id = "def-petrov",
            eco = "C42",
            name = "Petrov's Defense",
            variation = "Classical Russian Game",
            side = OpeningSide.BLACK,
            difficulty = "Intermediate",
            uciMoves = listOf("e2e4", "e7e5", "g1f3", "g8f6", "f3e5", "d7d6", "e5f3", "f6e4", "d2d4", "d6d5", "f1d3", "f8d6"),
            summary = "A famously solid, symmetrical counterattacking defense. Instead of passively defending e5, Black immediately counterattacks White's e4 pawn.",
            keyPlans = listOf(
                "Always kick White's knight with 3...d6! before taking on e4.",
                "Anchor your e4 knight with ...d5 and develop smoothly (...Bd6, ...O-O, ...Nc6/Bg4).",
                "Neutralize White's opening initiative and outplay them in balanced middlegames."
            ),
            commonTraps = listOf(
                "CRITICAL TRAP: Never mirror 3. Nxe5 Nxe4??—White plays 4. Qe2! and wins the knight or wins the queen after ...Qe7 Qxe4 d6 d4!"
            ),
            moveNotes = mapOf(
                4 to "Counterattack e4 directly instead of defending e5.",
                6 to "Essential intermediate move! Kick the e5 knight FIRST before capturing e4."
            )
        ),
        OpeningLine(
            id = "def-scandinavian",
            eco = "B01",
            name = "Scandinavian Defense",
            variation = "Qa5 Classical",
            side = OpeningSide.BLACK,
            difficulty = "Beginner",
            uciMoves = listOf("e2e4", "d7d5", "e4d5", "d8d5", "b1c3", "d5a5", "d2d4", "g8f6", "g1f3", "c8f5"),
            summary = "Immediate central confrontation on move 1. Black clears the d-file, develops the c8 bishop cleanly to f5/g4, and builds a Caro-Kann-like fortress with ...c6 and ...e6.",
            keyPlans = listOf(
                "Tuck the queen safely on a5 (or d6), then play ...c6 so the queen always has a retreat route to c7.",
                "Develop ...Bf5 or ...Bg4 before playing ...e6.",
                "Castle queenside or kingside depending on where White commits."
            ),
            commonTraps = listOf(
                "Always provide a ...c6 escape route for your a5 queen so Bd2 + Nd5/Nb5 discoveries never trap her."
            ),
            moveNotes = mapOf(
                2 to "Challenge White's e4 pawn right on move 1, steering the game onto your turf.",
                6 to "Pin the c3 knight temporarily and keep the queen active before tucking her on c7."
            )
        ),
        OpeningLine(
            id = "def-pirc",
            eco = "B07",
            name = "Pirc Defense",
            variation = "Classical Setup",
            side = OpeningSide.BLACK,
            difficulty = "Intermediate",
            uciMoves = listOf("e2e4", "d7d6", "d2d4", "g8f6", "b1c3", "g7g6", "g1f3", "f8g7", "f1e2", "e8g8", "e1g1", "c7c6"),
            summary = "A flexible, hypermodern counterpunching defense against 1.e4. Black allows White a big center, castles safely behind the g7 bishop, then breaks with ...e5 or ...c5.",
            keyPlans = listOf(
                "Complete kingside development quickly (...Nf6, ...g6, ...Bg7, ...O-O).",
                "Undermine White's center with ...e5, ...c5, or queenside ...b5 expansion.",
                "Use the g7 bishop to punish overextended White pawns."
            ),
            commonTraps = listOf(
                "Against the sharp Austrian Attack (4. f4), don't get passive—counterattack immediately with ...c5 or ...e5!"
            ),
            moveNotes = mapOf(
                6 to "Fianchetto the bishop to aim directly at White's central d4 pawn.",
                12 to "Solid universal move preparing either ...b5 or ...Qc7 and ...e5."
            )
        ),
        OpeningLine(
            id = "def-queens-indian",
            eco = "E12",
            name = "Queen's Indian Defense",
            variation = "Petrosian / Classical",
            side = OpeningSide.BLACK,
            difficulty = "Intermediate",
            uciMoves = listOf("d2d4", "g8f6", "c2c4", "e7e6", "g1f3", "b7b6", "g2g3", "c8b7", "f1g2", "f8e7", "e1g1", "e8g8"),
            summary = "The ideal partner to the Nimzo-Indian when White plays 3.Nf3. Black fianchettoes the light-squared bishop on b7 to lock down the e4 square from long range.",
            keyPlans = listOf(
                "Control the central e4 square with ...Bb7, ...Nf6, and ...Ne4.",
                "Challenge White's center with ...d5 or ...c5 once castled.",
                "Trade off White's active g2 bishop if possible to soften the light squares."
            ),
            commonTraps = listOf(
                "Watch the long diagonal after ...b6—make sure c6 or Bb4+ covers tactical ideas against the a8 rook."
            ),
            moveNotes = mapOf(
                6 to "Prepare ...Bb7 to control the vital e4 and d5 central squares.",
                8 to "The light-squared bishop dominates the a8–h1 diagonal."
            )
        )
    )
}
