package com.example

import com.example.ui.screens.splitSearchColumns
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchResultsLayoutTest {

  @Test
  fun `up to five results stay in one column`() {
    assertEquals(listOf((1..5).toList()), splitSearchColumns((1..5).toList()))
    assertEquals(listOf(emptyList<Int>()), splitSearchColumns(emptyList<Int>()))
  }

  @Test
  fun `more than five results wrap into a second column`() {
    val columns = splitSearchColumns((1..12).toList())
    assertEquals(2, columns.size)
    assertEquals((1..5).toList(), columns[0])
    assertEquals((6..12).toList(), columns[1])
  }
}
