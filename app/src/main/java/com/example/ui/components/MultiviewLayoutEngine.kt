package com.example.ui.components

import com.example.data.prefs.MultiViewSpec

data class TileBounds(val x: Int, val y: Int, val width: Int, val height: Int)

/**
 * Deterministic 16:9 tile placement for TiviMate 6.0 Multiview parity.
 * Mirrors C0138.m1260 and C2006.m7307/m7312/m7310: 24 dp margin, exact 16:9,
 * 2-col / 3-col grids, 4-corner PiP, 30% enlarged tile.
 */
object MultiviewLayoutEngine {
  fun bounds(
    containerW: Int,
    containerH: Int,
    count: Int,
    index: Int,
    isCornerLayout: Boolean,
    corner: Int,
    enlargedSlot: Int?,
    marginPx: Int = MultiViewSpec.MARGIN_DP,
  ): TileBounds {
    if (count <= 0 || index !in 0 until count) return TileBounds(0, 0, 0, 0)
    if (count == 1) return TileBounds(0, 0, containerW, containerH)

    if (!isCornerLayout) {
      val cols = if (count <= 4) 2 else 3
      val rows = (count + cols - 1) / cols
      val w = MultiViewSpec.gridWidth(containerW, count, marginPx)
      val h = MultiViewSpec.heightFor(w)
      val col = index % cols
      val row = index / cols
      val totalH = rows * h + (rows - 1) * marginPx
      val x = marginPx + col * (w + marginPx)
      val y = (containerH - totalH) / 2 + row * (h + marginPx)
      return TileBounds(x, y, w, h)
    }

    // Corner layout: main full-screen background + corner PiP tiles (C2006.m7310).
    val mainIndex = if (enlargedSlot == 0) 1 else 0
    if (index == mainIndex) return TileBounds(0, 0, containerW, containerH)

    val w = if (enlargedSlot == index) MultiViewSpec.enlargedWidth(containerW)
    else MultiViewSpec.cornerWidth(containerW, count, marginPx)
    val h = MultiViewSpec.heightFor(w)
    val cornerIdx = (corner + index - 1) % 4
    val fromRight = cornerIdx == 1 || cornerIdx == 2
    val fromBottom = cornerIdx >= 2
    // Stack additional corner tiles inward by one tile height + margin.
    val stack = (index - 1) / 4
    val x = if (fromRight) containerW - marginPx - w - stack * (w + marginPx)
    else marginPx + stack * (w + marginPx)
    val y = if (fromBottom) containerH - marginPx - h - stack * (h + marginPx)
    else marginPx + stack * (h + marginPx)
    return TileBounds(x, y, w, h)
  }
}
