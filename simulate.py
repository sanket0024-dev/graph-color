#!/usr/bin/env python3
"""
Independent cross-check of City Color's coloring rules against the shipped
level pack. Mirrors `game/ChromaticSolver.kt` and `game/CityColorGameState.kt`
in Python (a from-scratch second implementation, not a port — the point is
two independent implementations of the same rule agreeing), same role
pipe-rush's simulate.py plays for its grid levels.

Reads `levels_export.json`, produced by running:
    ./gradlew :androidApp:testDebugUnitTest --tests "*CityMapGeneratorTest*"
which regenerates every level's map (from its stored regionCount/seed) and
dumps its adjacency graph + claimed color count k. This script does NOT
replicate the Voronoi geometry itself — the geometry is Kotlin-only — it
independently re-verifies the *rule* that matters: k is the true tight
minimum, a valid k-coloring exists, and the tap-cycle/win-detection state
machine behaves correctly on that graph.

Run: python3 simulate.py
"""

import json
import os
import random
import sys

FUZZ_RUNS_PER_LEVEL = 100


def chromatic_number(adjacency):
    """Backtracking coloring solver — independent of the Kotlin implementation."""
    nodes = sorted(adjacency.keys(), key=lambda n: -len(adjacency[n]))
    if not nodes:
        return 0
    for k in range(1, len(nodes) + 1):
        if find_coloring(adjacency, nodes, k) is not None:
            return k
    return len(nodes)


def find_coloring(adjacency, nodes, k):
    color_of = {}

    def is_safe(node, color):
        return all(color_of.get(nb) != color for nb in adjacency[node])

    def backtrack(pos):
        if pos == len(nodes):
            return True
        node = nodes[pos]
        for color in range(k):
            if is_safe(node, color):
                color_of[node] = color
                if backtrack(pos + 1):
                    return True
                del color_of[node]
        return False

    return dict(color_of) if backtrack(0) else None


def is_connected(adjacency):
    if not adjacency:
        return True
    start = next(iter(adjacency))
    visited = {start}
    stack = [start]
    while stack:
        node = stack.pop()
        for nb in adjacency[node]:
            if nb not in visited:
                visited.add(nb)
                stack.append(nb)
    return len(visited) == len(adjacency)


class GameState:
    """
    Mirrors CityColorGameState.kt's tap-cycle + win-detection rules exactly,
    including the move-counting rule: a "move" is counted once per switch of
    attention to a different region, not once per tap. Cycling the same
    region through several colors in a row (deciding on its color) is one
    move; touching it again later, after some other region was touched in
    between, is a new move.

    Also mirrors the on-screen numbering and undo: `touch_order` lists
    colored regions oldest -> newest by last touch; a region's number is its
    1-based position, so numbers are always exactly 1..N (touching an
    already-numbered region moves it to the end and the ones after it shift
    down). `undo` uncolors the highest-numbered region and never changes
    `moves`.
    """

    def __init__(self, adjacency, k):
        self.adjacency = adjacency
        self.k = k
        self.color_of = {node: -1 for node in adjacency}
        self.moves = 0
        self.won = False
        self.last_touched = None
        self.touch_order = []

    def tap(self, region_id):
        if self.won:
            return False
        self.color_of[region_id] = (self.color_of[region_id] + 1) % self.k
        if region_id != self.last_touched:
            self.moves += 1
            self.last_touched = region_id
        if region_id in self.touch_order:
            self.touch_order.remove(region_id)
        self.touch_order.append(region_id)
        self.won = self._check_win()
        return self.won

    def labels(self):
        """region -> 1-based number, 0 if uncolored."""
        out = {node: 0 for node in self.adjacency}
        for index, region_id in enumerate(self.touch_order):
            out[region_id] = index + 1
        return out

    def undo(self):
        if self.won or not self.touch_order:
            return False
        last = self.touch_order.pop()
        self.color_of[last] = -1
        self.last_touched = None
        return True

    def _check_win(self):
        for node, c in self.color_of.items():
            if c == -1:
                return False
            for nb in self.adjacency[node]:
                if self.color_of[nb] == c:
                    return False
        return True

    def conflicting_regions(self):
        """Every colored region sharing a color with an already-colored neighbor. Mirrors CityColorGameState.conflictingRegions()."""
        conflicts = set()
        for node, c in self.color_of.items():
            if c == -1:
                continue
            for nb in self.adjacency[node]:
                if self.color_of[nb] == c:
                    conflicts.add(node)
                    conflicts.add(nb)
        return conflicts


def self_check_conflicting_regions():
    """
    Direct port of CityColorGameStateTest.kt's conflictingRegions cases,
    run once against a small synthetic graph (not one of the shipped
    levels) — same role that test plays on the Kotlin side.
    """
    # Path 0-1-2-3, 2 colors.
    adjacency = {0: [1], 1: [0, 2], 2: [1, 3], 3: [2]}
    state = GameState(adjacency, k=2)
    assert state.conflicting_regions() == set(), "fresh board should have no conflicts"

    state.tap(0)  # -1 -> 0
    state.tap(1)  # -1 -> 0
    state.tap(1)  # 0 -> 1 (still one touch; differs from region 0 -> no conflict)
    state.tap(2)  # -1 -> 0 (differs from region 1's color 1 -> no conflict)
    state.tap(3)  # -1 -> 0 (same as region 2's color 0 -> conflict)
    assert state.conflicting_regions() == {2, 3}, state.conflicting_regions()

    state.undo()  # removes region 3, the highest-numbered
    assert state.conflicting_regions() == set(), "undoing the conflicting region should clear the conflict"

    print("self_check_conflicting_regions: OK")


def fuzz_reaches_win(adjacency, k, coloring, seed):
    """
    Applies a known-valid coloring via the *real* tap-cycle rule (each tap
    is `color = (color + 1) % k`, starting from -1/uncolored — so reaching
    color `c` takes `c + 1` taps, all on the same region), in a randomly
    shuffled region order, and checks the state machine reaches `won` with
    exactly the expected move count.

    Expected moves = number of distinct regions touched, *not* total taps:
    per the move-counting rule (2026-09-15 revision — see PLAN.md and
    CityColorGameState.kt), several taps in a row on the same untouched-
    since region collapse into a single move. Since this fuzz walks each
    region exactly once (in shuffled order) and never revisits one, that's
    just `len(order)`.

    This deliberately does NOT rely on random taps stumbling onto a
    solution by blind luck — an earlier version of this script tried that
    and it's statistically hopeless for an 18-region/4-color graph (that
    was a flaw in the test, not a bug in the game: the independent
    chromatic-number/solvability checks above already prove a solution
    exists). What actually needs fuzzing is the win-detection and
    move-counting bookkeeping across many different play orders, which this
    does directly.
    """
    rng = random.Random(seed)
    state = GameState(adjacency, k)
    order = list(adjacency.keys())
    rng.shuffle(order)
    for region in order:
        taps_needed = coloring[region] + 1
        for _ in range(taps_needed):
            state.tap(region)
    expected_labels = {region: index + 1 for index, region in enumerate(order)}
    return state.won and state.moves == len(order) and state.labels() == expected_labels


def fuzz_undo(adjacency, k, coloring, seed):
    """
    Colors all but one region (in shuffled order, so the level can't have
    been won yet), then checks: numbering is exactly 1..N in touch order;
    recoloring the first-touched region renumbers it to the highest and
    shifts the rest down; and repeated undo uncolors the highest-numbered
    region each time, keeps numbers contiguous, never changes `moves`, and
    finally returns False when nothing is left to undo.
    """
    rng = random.Random(seed)
    state = GameState(adjacency, k)
    order = list(adjacency.keys())
    rng.shuffle(order)
    order = order[:-1]  # leave one region uncolored so a win can't happen

    for region in order:
        for _ in range(coloring[region] + 1):
            state.tap(region)
    if state.won or state.labels() != {**{n: 0 for n in adjacency}, **{r: i + 1 for i, r in enumerate(order)}}:
        return False

    # Go back to the very first region and recolor it: it becomes the highest number.
    state.tap(order[0])
    order = order[1:] + [order[0]]
    if state.labels() != {**{n: 0 for n in adjacency}, **{r: i + 1 for i, r in enumerate(order)}}:
        return False

    moves_before_undo = state.moves
    while order:
        expected_removed = order.pop()
        if not state.undo():
            return False
        if state.color_of[expected_removed] != -1:
            return False
        if state.labels() != {**{n: 0 for n in adjacency}, **{r: i + 1 for i, r in enumerate(order)}}:
            return False
        if state.moves != moves_before_undo:
            return False
    return state.undo() is False


def main():
    self_check_conflicting_regions()

    repo_root = os.path.dirname(os.path.abspath(__file__))
    export_path = os.path.join(repo_root, "levels_export.json")
    if not os.path.exists(export_path):
        print(f"error: {export_path} not found.")
        print('Generate it first: ./gradlew :androidApp:testDebugUnitTest --tests "*CityMapGeneratorTest*"')
        sys.exit(1)

    with open(export_path) as f:
        levels = json.load(f)

    failures = []
    for level in levels:
        label = f"Level {level['id']} ({level['title']}, {level['chapter']})"
        adjacency = {int(k): [int(x) for x in v] for k, v in level["adjacency"].items()}
        claimed_k = level["k"]

        if not is_connected(adjacency):
            failures.append(f"{label}: FAIL disconnected map")
            continue

        actual_k = chromatic_number(adjacency)
        if actual_k != claimed_k:
            failures.append(f"{label}: FAIL Kotlin claimed k={claimed_k}, Python independently computed k={actual_k}")
            continue

        if find_coloring(adjacency, sorted(adjacency.keys()), claimed_k) is None:
            failures.append(f"{label}: FAIL no valid {claimed_k}-coloring exists (contradicts chromatic_number)")
            continue

        if find_coloring(adjacency, sorted(adjacency.keys()), claimed_k - 1) is not None:
            failures.append(f"{label}: FAIL k={claimed_k} is not the tight minimum — a {claimed_k - 1}-coloring exists")
            continue

        coloring = find_coloring(adjacency, sorted(adjacency.keys()), claimed_k)
        wins = sum(1 for run in range(FUZZ_RUNS_PER_LEVEL) if fuzz_reaches_win(adjacency, claimed_k, coloring, seed=run))
        if wins != FUZZ_RUNS_PER_LEVEL:
            failures.append(f"{label}: FAIL only {wins}/{FUZZ_RUNS_PER_LEVEL} random-tap fuzz runs reached a win")
            continue

        undo_ok = sum(1 for run in range(FUZZ_RUNS_PER_LEVEL) if fuzz_undo(adjacency, claimed_k, coloring, seed=run))
        if undo_ok != FUZZ_RUNS_PER_LEVEL:
            failures.append(f"{label}: FAIL only {undo_ok}/{FUZZ_RUNS_PER_LEVEL} numbering/undo fuzz runs behaved correctly")
            continue

        print(f"{label}: OK ({len(adjacency)} districts, k={claimed_k}, {FUZZ_RUNS_PER_LEVEL}/{FUZZ_RUNS_PER_LEVEL} fuzz wins, {FUZZ_RUNS_PER_LEVEL}/{FUZZ_RUNS_PER_LEVEL} numbering+undo)")

    print()
    if failures:
        print(f"{len(failures)} FAILURE(S):")
        for f in failures:
            print(f"  {f}")
        sys.exit(1)
    else:
        print(f"All {len(levels)} levels passed independent Python cross-validation.")


if __name__ == "__main__":
    main()
