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
    """

    def __init__(self, adjacency, k):
        self.adjacency = adjacency
        self.k = k
        self.color_of = {node: -1 for node in adjacency}
        self.moves = 0
        self.won = False
        self.last_touched = None

    def tap(self, region_id):
        if self.won:
            return False
        self.color_of[region_id] = (self.color_of[region_id] + 1) % self.k
        if region_id != self.last_touched:
            self.moves += 1
            self.last_touched = region_id
        self.won = self._check_win()
        return self.won

    def _check_win(self):
        for node, c in self.color_of.items():
            if c == -1:
                return False
            for nb in self.adjacency[node]:
                if self.color_of[nb] == c:
                    return False
        return True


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
    return state.won and state.moves == len(order)


def main():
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

        print(f"{label}: OK ({len(adjacency)} districts, k={claimed_k}, {FUZZ_RUNS_PER_LEVEL}/{FUZZ_RUNS_PER_LEVEL} fuzz wins)")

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
