package com.example.core

/**
 * Generates boolean grid masks defining recognizable silhouettes for Shape Mode.
 */
object ShapeMasks {

    fun buildMask(shape: ShapeType): Pair<Pair<Int, Int>, Set<GridPoint>> {
        val pattern = when (shape) {
            ShapeType.HEART -> listOf(
                ".###.###.",
                "#########",
                "#########",
                "#########",
                ".#######.",
                "..#####..",
                "...###...",
                "....#...."
            )
            ShapeType.BUTTERFLY -> listOf(
                "###...###",
                "####.####",
                "#########",
                ".#######.",
                "#########",
                "####.####",
                "###...###",
                ".#.....#."
            )
            ShapeType.STAR -> listOf(
                "....#....",
                "...###...",
                "#########",
                ".#######.",
                "..#####..",
                ".###.###.",
                "##.....##",
                "#.......#"
            )
            ShapeType.CAT -> listOf(
                "#.......#",
                "##.....##",
                "#########",
                "#########",
                ".#######.",
                ".#######.",
                "#########",
                ".#######."
            )
            ShapeType.FISH -> listOf(
                "...####.#",
                "..#######",
                ".########",
                "#########",
                "#########",
                ".########",
                "..#######",
                "...####.#"
            )
            ShapeType.ROCKET -> listOf(
                "...###...",
                "..#####..",
                "..#####..",
                ".#######.",
                ".#######.",
                "#########",
                "##.###.##",
                "#..###..#"
            )
            ShapeType.FLOWER -> listOf(
                "..##.##..",
                ".#######.",
                "#########",
                "####.####",
                "#########",
                ".#######.",
                "..#####..",
                "...###..."
            )
            ShapeType.TREE -> listOf(
                "...###...",
                "..#####..",
                ".#######.",
                "#########",
                ".#######.",
                "#########",
                "...###...",
                "...###..."
            )
            ShapeType.HOUSE -> listOf(
                "....#....",
                "...###...",
                "..#####..",
                ".#######.",
                "#########",
                ".#######.",
                ".#######.",
                ".#######."
            )
            ShapeType.DIAMOND -> listOf(
                "....#....",
                "...###...",
                "..#####..",
                ".#######.",
                "#########",
                ".#######.",
                "..#####..",
                "...###...",
                "....#...."
            )
        }

        val height = pattern.size
        val width = pattern.first().length
        val cells = mutableSetOf<GridPoint>()
        for (y in pattern.indices) {
            val row = pattern[y]
            for (x in row.indices) {
                if (row[x] == '#') {
                    cells.add(GridPoint(x, y))
                }
            }
        }
        return (width to height) to cells
    }
}
