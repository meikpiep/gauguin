package org.piepmeyer.gauguin.difficulty.human.strategy

import org.piepmeyer.gauguin.difficulty.human.HumanSolverCache
import org.piepmeyer.gauguin.difficulty.human.HumanSolverStrategy
import org.piepmeyer.gauguin.difficulty.human.HumanSolverStrategyResult
import org.piepmeyer.gauguin.difficulty.human.PossiblesReducer
import org.piepmeyer.gauguin.grid.Grid

/**
 * Finds a set of two possibles which occur in two lines and counts its minimum existence in all
 * combinations.
 */
class PairOfPossiblesExhaustingTwoLines : HumanSolverStrategy {
    override fun fillCells(
        grid: Grid,
        cache: HumanSolverCache,
    ): HumanSolverStrategyResult {
        val lines = cache.adjacentlines(2)

        val digits = grid.variant.possibleDigits.toList()

        val combinations =
            digits.flatMapIndexed { index, firstPossible ->
                digits.drop(index + 1).map { setOf(it, firstPossible) }
            }

        lines.forEach { dualLines ->

            val (cagesIntersectingWithLines, possiblesInLines) =
                GridLineHelper.getIntersectingCagesAndPossibleCombinations(
                    dualLines,
                    cache,
                )

            combinations.forEach { combinationOfPossibles ->
                val cageMinimumOccurences =
                    cagesIntersectingWithLines.associateWith { cage ->
                        checkNotNull(possiblesInLines[cage]).minOf { combinationOfPossibles.intersect(it).size }
                    }

                val minimumOccurences = cageMinimumOccurences.values.sum()

                if (minimumOccurences > 1) {
                    cageMinimumOccurences
                        .filter { (cage, _) -> dualLines.cageContainedCompletly(cage) }
                        .forEach { (cage, minimumOccurence) ->
                            val occurencesLeft = 4 - minimumOccurences + minimumOccurence

                            val invalidPossibles =
                                checkNotNull(possiblesInLines[cage]).filter {
                                    combinationOfPossibles
                                        .intersect(
                                            it,
                                        ).size > occurencesLeft
                                }

                            if (invalidPossibles.isNotEmpty()) {
                                val validPossiblesList = checkNotNull(possiblesInLines[cage]).toSet() - invalidPossibles.toSet()
                                val validPossiblesIntArray = validPossiblesList.map { it.toIntArray() }

                                val reduced = PossiblesReducer(cage).reduceToPossibleCombinations(validPossiblesIntArray)

                                if (reduced) {
                                    return HumanSolverStrategyResult.Success(cage.cells)
                                }
                            }
                        }
                }
            }
        }

        return HumanSolverStrategyResult.NothingChanged()
    }
}
