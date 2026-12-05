package org.piepmeyer.gauguin.game

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.piepmeyer.gauguin.creation.GridBuilder
import org.piepmeyer.gauguin.creation.cage.GridCageType
import org.piepmeyer.gauguin.preferences.ApplicationPreferences
import org.piepmeyer.gauguin.preferences.StatisticsManagerWriting

class GameTest :
    FunSpec(
        {
            test("restart game clears all values and all possible values") {
                val preferences =
                    mockk<ApplicationPreferences> {
                        every { showDupedDigits() } returns true
                    }

                val game = gameWithSmallGrid(preferences)

                game.restartGame()

                game.grid.cells.forEach { it.userValue shouldBe null }
                game.grid.cells.forEach { it.possibles.shouldBeEmpty() }

                stopKoin()
            }

            test("restart game clears last modified flags of all cells") {
                startKoin { }

                val preferences =
                    mockk<ApplicationPreferences> {
                        every { showDupedDigits() } returns true
                    }

                val game = gameWithSmallGrid(preferences)

                game.restartGame()

                game.grid.cells.forEach { it.isLastModified shouldBe false }
            }

            test("revealing a cell sets the correct user value and clears possible numbers") {
                val preferences =
                    mockk<ApplicationPreferences> {
                        every { showDupedDigits() } returns true
                        every { removePencils() } returns true
                    }
                val statisticsManager =
                    mockk<StatisticsManagerWriting> {
                        every { puzzleStartedToBePlayed() } just runs
                        every { storeStreak(false) } just runs
                    }

                val smallGrid =
                    GridBuilder(2)
                        .addCageMultiply(2, GridCageType.ANGLE_RIGHT_BOTTOM)
                        .addCageSingle(2)
                        .createGrid()
                smallGrid.isActive = true

                val cellToReveal = smallGrid.cells[0]

                cellToReveal.addPossible(1)
                cellToReveal.addPossible(2)
                cellToReveal.value = 2
                cellToReveal.userValue = 1
                smallGrid.selectedCell = cellToReveal

                val game =
                    Game(
                        initalGrid = smallGrid,
                        mockk(relaxed = true),
                        statisticsManager,
                        preferences,
                    )

                game.revealCell(cellToReveal)

                cellToReveal.possibles.shouldBeEmpty()
                cellToReveal.userValue shouldBe 2
            }

            test("revealing a cell cannot be undone") {
                val smallGrid =
                    GridBuilder(2)
                        .addCageSingle(2)
                        .addCageSingle(1)
                        .addCageSingle(1)
                        .addCageSingle(2)
                        .createGrid()
                smallGrid.isActive = true

                val cellToReveal = smallGrid.cells[0]

                val game =
                    Game(
                        initalGrid = smallGrid,
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                    )

                game.revealCell(cellToReveal)

                game.undoManager.undoPossibleState.value shouldBe false
            }

            test("undoing one step skips revealed cell") {
                val smallGrid =
                    GridBuilder(2)
                        .addCageSingle(2)
                        .addCageSingle(1)
                        .addCageSingle(1)
                        .addCageSingle(2)
                        .createGrid()
                smallGrid.isActive = true

                val cellToReveal = smallGrid.cells[0]
                val cellToEnterNumber = smallGrid.cells[1]

                cellToReveal.value = 2
                cellToEnterNumber.value = 1

                val game =
                    Game(
                        initalGrid = smallGrid,
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                    )

                game.enterNumber(1, cellToEnterNumber)
                game.revealCell(cellToReveal)

                game.undoOneStep()

                cellToReveal.isCheated shouldBe true
                cellToReveal.userValue shouldBe 2
                cellToEnterNumber.userValue shouldBe null
            }

            test("entering a number in a revealed cell is not allowed") {
                val smallGrid =
                    GridBuilder(2)
                        .addCageMultiply(2, GridCageType.ANGLE_RIGHT_BOTTOM)
                        .addCageSingle(2)
                        .createGrid()
                smallGrid.isActive = true

                val revealedCell = smallGrid.cells[0]

                revealedCell.value = 2
                revealedCell.userValue = 2
                revealedCell.isCheated = true
                smallGrid.selectedCell = revealedCell

                val game =
                    Game(
                        initalGrid = smallGrid,
                        mockk(),
                        mockk(),
                        mockk(),
                    )

                game.enterNumber(1, revealedCell)

                revealedCell.userValue shouldBe 2
            }

            test("fillSingleCagesInNewGrid fills userValues of single cages") {
                val preferences =
                    mockk<ApplicationPreferences> {
                        every { removePencils() } returns false
                    }

                val grid =
                    GridBuilder(3)
                        .addCageMultiply(1, GridCageType.TRIPLE_HORIZONTAL)
                        .addCageSingle(2)
                        .addCageSingle(3)
                        .addCageSingle(4)
                        .addCageMultiply(1, GridCageType.TRIPLE_HORIZONTAL)
                        .createGrid()

                grid.getCell(3).value = 2
                grid.getCell(4).value = 3
                grid.getCell(5).value = 4

                val game =
                    Game(
                        initalGrid = grid,
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                        preferences,
                    )

                game.fillSingleCagesInNewGrid()

                grid.getCell(0).userValue shouldBe null
                grid.getCell(1).userValue shouldBe null
                grid.getCell(2).userValue shouldBe null
                grid.getCell(3).userValue shouldBe 2
                grid.getCell(4).userValue shouldBe 3
                grid.getCell(5).userValue shouldBe 4
                grid.getCell(6).userValue shouldBe null
                grid.getCell(7).userValue shouldBe null
                grid.getCell(8).userValue shouldBe null
            }

            test("fillSingleCagesInNewGrid with remove pencils deletes pencils marks") {
                val preferences =
                    mockk<ApplicationPreferences> {
                        every { removePencils() } returns true
                    }

                val grid =
                    GridBuilder(3)
                        .addCageMultiply(1, GridCageType.TRIPLE_HORIZONTAL)
                        .addCageSingle(2)
                        .addCageSingle(3)
                        .addCageSingle(4)
                        .addCageMultiply(1, GridCageType.TRIPLE_HORIZONTAL)
                        .createGrid()

                grid.addPossiblesAtNewGame()

                grid.getCell(3).value = 1
                grid.getCell(4).value = 2
                grid.getCell(5).value = 3

                val game =
                    Game(
                        initalGrid = grid,
                        mockk(relaxed = true),
                        mockk(relaxed = true),
                        preferences,
                    )

                game.fillSingleCagesInNewGrid()

                grid.getCell(0).possibles shouldBe setOf(2, 3)
                grid.getCell(1).possibles shouldBe setOf(1, 3)
                grid.getCell(2).possibles shouldBe setOf(1, 2)
                grid.getCell(3).possibles shouldBe emptySet()
                grid.getCell(4).possibles shouldBe emptySet()
                grid.getCell(5).possibles shouldBe emptySet()
                grid.getCell(6).possibles shouldBe setOf(2, 3)
                grid.getCell(7).possibles shouldBe setOf(1, 3)
                grid.getCell(8).possibles shouldBe setOf(1, 2)
            }
        },
    )

private fun gameWithSmallGrid(preferences: ApplicationPreferences): Game {
    val smallGrid =
        GridBuilder(2)
            .addCageMultiply(2, GridCageType.ANGLE_RIGHT_BOTTOM)
            .addCageSingle(2)
            .createGrid()

    smallGrid.cells[0].userValue = 2
    smallGrid.cells[1].addPossible(1)
    smallGrid.cells[1].addPossible(2)

    return Game(
        initalGrid = smallGrid,
        gridUI = mockk(relaxed = true),
        statisticsManager = mockk(relaxed = true),
        applicationPreferences = preferences,
    )
}
