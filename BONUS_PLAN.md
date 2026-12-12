# COBRA Ludo — Bonus Plan: COBRA Boss Raid

Decided by the team on 12.12.2026, from the candidates in [BONUS.md](BONUS.md).
The bonus is built **after** the required Iteration 3 work and must never delay it ([WORK_PLAN_ITERATION3.md](WORK_PLAN_ITERATION3.md)).

---

## 1. The idea

A giant COBRA wakes up in the middle of the board. All players must work together to defeat it.
The cobra blocks squares, curses players and slows them down. The players hurt it by answering questions correctly, landing on strike squares and combining their moves.
Only after the cobra is defeated do the players go back to competing with each other for first place.
So during one game, rivals become allies and then rivals again, which also fits the team name.

---

## 2. Rules (version 1)

### 2.1 Turning the raid on

- **Game Setup** gets a check box, **COBRA Boss Raid**. It is **off by default**, so the required game works exactly as the SRS specifies.
- The raid is available on **Medium and Hard** only, because those boards have question squares. On Easy the check box is disabled.
- With the check box off, nothing in the game changes. JUnit checks this (section 6).

### 2.2 The two phases

| Phase | When | What changes |
|---|---|---|
| **Raid** | From the first turn until the cobra is defeated or flees | Players are allies: no captures, nobody can reach the final home square, and the cobra acts every round |
| **Race** | After the raid ends | The normal rules apply. This is the usual competitive game. |

### 2.3 The cobra's health

- Health = **5 × number of players**: 10, 15 or 20. A bar in the centre of the board shows it.
- If the cobra is still alive after **12 rounds**, it **flees**. The raid ends with no reward and the race starts. This guarantees that every game can finish.

### 2.4 How players hurt the cobra

| Action | Damage |
|---|---|
| Correct answer on a question square | Same as the question's steps in SRS Table 3: Easy 1, Medium 2, Hard 3 |
| Landing exactly on a **strike square** | 1 |
| **Combo**: the previous player also damaged the cobra in their turn | +1 extra |
| Wrong answer on a question square | The cobra heals 1 (never above its starting health) |

The normal question movement still applies: forward on a correct answer, back on a wrong one.

**Strike squares:** at the start of the game the raid marks 4 regular squares on the shared track, one in each quarter of the track. Board generation (Template Method) does not change; the marks belong to the raid, not to the board.

### 2.5 What the cobra does

After every full round, the cobra takes one action, chosen at random:

| Action | Chance | Effect |
|---|---|---|
| **Venom** | 40% | One empty regular square on the shared track is blocked until the cobra's next action. No piece may end its move there; passing over it is allowed. |
| **Curse** | 30% | The leading player (the most steps travelled) loses their next turn. This reuses the existing `LOSE_NEXT_TURN` behaviour, and it helps the players who are behind. |
| **Hiss** | 30% | Nothing happens; a message is shown. |

### 2.6 During the raid

- **No captures.** Landing on an opponent's piece works as it does on a safe square (existing rule).
- **The final home square is sealed.** Pieces may move along their home path but cannot reach the last square. A move that would reach it is not legal.
- Surprise squares, arrows, the dice and the three-sixes rule work as usual.

### 2.7 End of the raid

- The cobra's health reaches 0: **"The COBRA is defeated!"**
  - The player who dealt the final blow gets **one extra roll**.
  - The race starts: captures are allowed again and the home square is open.
- The cobra flees after 12 rounds: **"The COBRA escaped!"** The race starts with no extra roll.
- The results screen adds one line: *Boss defeated in round N. Most damage: <name>* (or *The COBRA escaped*).
- `history.csv` **does not change** (DC-06), so Game History and the course template are not affected.

All numbers (health per player, 12 rounds, damage, action chances) are constants in a single class, so they can be tuned after the play test on 18.12.

---

## 3. Design

| Part | Layer | Pattern | Notes |
|---|---|---|---|
| `BossRaid` (new) | Model | **State** (`RaidPhase`: `RAID`, `DEFEATED`, `ESCAPED`) | Health, round counter, strike squares, blocked square, damage per player, last damager (for the combo) |
| `BossAction` (new interface) with `VenomAction`, `CurseAction`, `HissAction` | Model | **Strategy** | `BossRaid` picks one each round with the game's `Random`, so tests can use a fixed seed |
| `BossRaidConfig` (new) | Model | — | All constants from section 2 |
| `GameSetting` | Model | — | New field `bossRaid`. The existing constructor stays and means "off", so the current tests keep compiling. |
| `Game` | Model | — | Holds an optional `BossRaid`; `null` when the raid is off |
| `GameManager` | Model | — | Hooks: during the raid, skip captures and remove illegal moves (venom square, final home square) in `getLegalMoves`; deal damage after a question or a move; let the cobra act when a round ends |
| `GameEvent.Type` | Model | **Observer** | New types `BOSS_DAMAGED`, `BOSS_ACTED`, `RAID_ENDED`. Check every `switch` on `GameEvent.Type` so none breaks. |
| `GameSetupView` | View | — | The check box; disabled on Easy |
| `BossRaidPanel` (new) | View | — | Cobra picture and health bar in the board centre, plus a message for each cobra action |
| `BoardView` | View | — | Draw the strike squares and the venom square |
| `GameController` | Controller | — | Pass the check box value to `GameSetting`; react to the new events; show the end-of-raid message |
| `ResultsView`, `RulesView` | View | — | The results line and a "COBRA Boss Raid" section in the rules |

Rules stay in the Model, screens in the View, and the Controller connects them, as in the rest of the project. No new files: the raid is not saved.

---

## 4. Task allocation

Same branches as Iteration 3 (`dev/<name>`). Every bonus PR title starts with **"Bonus:"**, and each one is reviewed by another member.

### `dev/roni` — Roni Gurevich (raid core)

| Task |
|---|
| `BossRaid`, `RaidPhase`, `BossRaidConfig`: health, damage, combo, healing, round counter, flee after 12 rounds |
| `GameSetting.bossRaid`, and `Game` holds the raid (only on Medium/Hard) |
| `GameManager` hooks: no captures and a sealed final home square during the raid; damage after answers and moves; extra roll for the final blow |
| New `GameEvent` types |
| JUnit: `BossRaidTest` (at least 10 tests) |

### `dev/adi` — Adi Belso (cobra actions)

| Task |
|---|
| `BossAction` with `VenomAction`, `CurseAction`, `HissAction` (Strategy) |
| Venom: choose an empty regular shared-track square; remove moves that end on it from `getLegalMoves` |
| Curse: find the leading player; reuse the `LOSE_NEXT_TURN` logic |
| Run one cobra action when a round ends (hook provided by Roni) |
| JUnit: `BossActionTest` (at least 10 tests, fixed `Random` seed) |
| Final jar with the bonus included |

### `dev/alina` — Alina Pavlicheva (raid screens)

| Task |
|---|
| `BossRaidPanel`: cobra picture, health bar and action messages in the board centre |
| `BoardView`: strike-square and venom-square markers (colour **and** an icon, not colour only) |
| `GameSetupView`: the check box, disabled on Easy |
| Class diagram: the new classes and patterns |

### `dev/daria` — Daria Glikman (Product Owner: wiring, rules, acceptance)

| Task |
|---|
| `GameController`: pass the setting on; handle `BOSS_DAMAGED`, `BOSS_ACTED` and `RAID_ENDED`; show the defeat/escape message |
| `ResultsView` line; "COBRA Boss Raid" section in `RulesView` |
| Acceptance tests BR-01..BR-12 (section 6) and the play test that tunes the numbers |
| "Bonus" section in `iteration3_report_COBRA` and in the user guide |

---

## 5. Schedule

The required work has priority. The bonus is merged only after the Iteration 3 PRs for US 1–5 (16.12).

| Date | Work |
|---|---|
| **13.12** | Short meeting (Roni): confirm sections 2–3, the hook names in `GameManager` and the new event types |
| **13–16.12** | Roni and Adi: Model and JUnit on their branches, after their required tasks |
| **15–17.12** | Alina and Daria: View and Controller, against the agreed method names |
| **17.12** | ▶ Bonus PRs merged: Model first, then View and Controller |
| **18.12** | Play test on Medium and Hard; tune the constants; acceptance tests BR-01..BR-12; fix defects |
| **19.12** | Code freeze; tag `v0.3-iteration3` (with the bonus if it passed); final jar |

### Cut list if time runs out

Build in this order. Anything not working on 18.12 is left out, and the check box is hidden so the game works exactly as the SRS specifies.

1. **Must:** health and damage from correct answers, the two phases, flee after 12 rounds, the health bar, the setup check box.
2. **Should:** strike squares, no captures and sealed home during the raid, venom.
3. **Could:** curse, combo, healing on a wrong answer, extra roll for the final blow, the results line.

---

## 6. Tests

### JUnit (with the existing tests, `mvn test` must stay green)

| Class | Examples |
|---|---|
| `BossRaidTest` (Roni) | Health 10/15/20 by player count; correct Easy/Medium/Hard answer deals 1/2/3; strike square deals 1; combo +1; wrong answer heals 1 but never above the start; health reaches 0 → `DEFEATED`; round 12 ends → `ESCAPED`; no capture during the raid; final home square is not a legal move during the raid but is legal after it; raid off → no `BossRaid` at all; Easy → raid cannot be enabled |
| `BossActionTest` (Adi) | Venom picks an empty regular square; a move ending on the venom square is not legal; passing over it is legal; venom moves on the next action; curse hits the leader; hiss changes nothing; the same seed gives the same actions |

### Acceptance (Daria, run the jar)

| ID | Test | Expected |
|---|---|---|
| BR-01 | Start a Medium game with the raid off | The game is identical to the required game; no cobra |
| BR-02 | Choose Easy in setup | The raid check box is disabled |
| BR-03 | Start Medium with 3 players and the raid on | The cobra appears with health 15; 4 strike squares are marked |
| BR-04 | Answer a Hard question correctly | Health drops by 3; the piece moves as usual |
| BR-05 | Two players damage the cobra in a row | The second hit deals 1 extra |
| BR-06 | Land on an opponent during the raid | No capture |
| BR-07 | Try to reach the final home square during the raid | The move is not offered |
| BR-08 | Venom appears | The square is marked; no piece can end its move there |
| BR-09 | Curse appears | The leading player loses their next turn |
| BR-10 | Defeat the cobra | Message; the final blow gives an extra roll; captures work again |
| BR-11 | Keep the cobra alive for 12 rounds | "The COBRA escaped"; the race starts |
| BR-12 | Finish a raid game | The results show the raid line; `history.csv` has the usual template columns |

---

## 7. Risks

| Risk | Mitigation |
|---|---|
| The bonus delays required work | Starts only after the required tasks; merged after 16.12; can be hidden behind the check box |
| `GameManager` merge conflicts (Roni ↔ Adi) | Roni adds the hooks first; Adi's actions are separate classes and only plug into the hook |
| The raid never ends or is too easy | The cobra flees after 12 rounds; constants are tuned in the play test |
| A player has no legal move because home is sealed | The turn passes, as it already does when there is no legal move |
| Existing tests break | The old `GameSetting` constructor means "raid off"; the full `mvn test` runs before every bonus merge |
