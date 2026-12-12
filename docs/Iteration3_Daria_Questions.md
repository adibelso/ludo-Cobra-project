# Iteration 3 question submissions

Contributor: Daria Glikman. The question bank maintainer can assign the next available IDs in the wizard.
Levels were chosen to balance the bank (on 12.12: 11 Easy, 15 Medium, 12 Hard).

## Stubs and drivers, Easy

A developer wants to test the Game History screen before the class that reads saved games is finished. She writes a small temporary class that the screen calls and that simply returns three fixed game records. What is this temporary class called?

1. A driver
2. A stub
3. A regression test
4. A prototype

Correct answer: **2**

Source: Practice 5 — Stubs and Drivers, slides 47–48; Lecture 07 — Component and Integration Testing, slide 28.

## Cyclomatic complexity, Hard

The control-flow graph of a method has 9 edges and 7 nodes. What is its cyclomatic complexity, and what does the value mean for white-box testing?

1. 2 — two test cases are always enough to test the method.
2. 4 — at most 4 independent paths are needed to cover every line of the method.
3. 4 — exactly 4 test cases are needed for full path coverage, including every loop repetition.
4. 16 — the method is practically untestable.

Correct answer: **2**

Explanation: edges − nodes + 2 = 9 − 7 + 2 = 4, the maximum number of independent paths required for full line coverage. Path coverage of loops can need many more test cases.

Source: Lecture 06 — Cyclomatic Complexity, slides 23–24.
