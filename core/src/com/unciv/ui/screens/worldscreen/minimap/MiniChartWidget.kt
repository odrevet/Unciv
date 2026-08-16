package com.unciv.ui.screens.worldscreen.minimap

import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.unciv.logic.civilization.Civilization
import com.unciv.ui.components.widgets.TranslatedSelectBox
import com.unciv.ui.components.input.onChange
import com.unciv.ui.screens.basescreen.BaseScreen
import com.unciv.ui.screens.victoryscreen.DataPoint
import com.unciv.ui.screens.victoryscreen.LineChart
import com.unciv.ui.screens.victoryscreen.RankingType
import com.unciv.ui.screens.victoryscreen.VictoryScreen

class MiniChartWidget(
    private var viewingCiv: Civilization
) : Table(BaseScreen.skin) {
    private var rankingType = RankingType.Score
    private val lineChart = LineChart(viewingCiv)
    private val rankingTypeSelect = TranslatedSelectBox(
        RankingType.entries.map { it.label }, rankingType.name
    )

    init {
        add(rankingTypeSelect).pad(3f).fillX().row()
        add(lineChart).grow().pad(3f)

        rankingTypeSelect.onChange {
            rankingType = RankingType.entries
                .firstOrNull { it.label == rankingTypeSelect.selected.value }
                ?: RankingType.Score
            updateChart()
        }
    }

    fun update(viewingCiv: Civilization) {
        this.viewingCiv = viewingCiv
        updateChart()
    }

    private fun updateChart() {
        val dataPoints = getLineChartData()
        lineChart.update(dataPoints, viewingCiv)
    }

    private fun getLineChartData(): List<DataPoint<Int>> {
        val gameInfo = viewingCiv.gameInfo
        val dataPoints = gameInfo.civilizations.asSequence()
            .filter { it.isMajorCiv() }
            .filter { VictoryScreen.canViewCivStats(gameInfo, viewingCiv, it) }
            .flatMap { civ ->
                civ.statsHistory
                    .filterValues { it.containsKey(rankingType) }
                    .map { (turn, data) -> Pair(turn, Pair(civ, data.getValue(rankingType))) }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { group -> group.value.toMap() }
            .flatMap { turn ->
                turn.value.map { (civ, value) -> DataPoint(turn.key, value, civ) }
            }.toMutableList()

        if (dataPoints.isEmpty())
            return emptyList()

        val pointsByCiv = dataPoints.sortedBy { it.x }.groupBy { it.civ }
        val actualTurn = dataPoints.maxOf { it.x }
        for (civ in pointsByCiv.keys.filterNot { it.isDefeated() })
            if (pointsByCiv[civ]!!.last().x != actualTurn)
                dataPoints += DataPoint(actualTurn, civ.getStatForRanking(rankingType), civ)

        return dataPoints
    }
}
