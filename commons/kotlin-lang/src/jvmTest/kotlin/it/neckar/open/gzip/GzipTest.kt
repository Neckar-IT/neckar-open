package it.neckar.open.gzip

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class GzipTest {
  @Test
  fun `ungzip restores the text gzip compressed`() {
    assertThat(ungzip(gzip("Hello, World!")).decodeToString()).isEqualTo("Hello, World!")
  }
}
