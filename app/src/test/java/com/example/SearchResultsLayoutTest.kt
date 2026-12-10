package com.example

import com.example.ui.screens.splitSearchPages
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchResultsLayoutTest {

  @Test
  fun `ten or fewer results fit one column on one page`() {
    val pages = splitSearchPages((1..10).toList())
    assertEquals(1, pages.size)
    assertEquals(listOf((1..10).toList()), pages[0])
    assertEquals(emptyList<List<Int>>(), splitSearchPages(emptyList<Int>()))
  }

  @Test
  fun `a page holds at most two columns of ten`() {
    val pages = splitSearchPages((1..25).toList())
    assertEquals(2, pages.size)
    assertEquals(listOf((1..10).toList(), (11..20).toList()), pages[0])
    assertEquals(listOf((21..25).toList()), pages[1])
  }
}
