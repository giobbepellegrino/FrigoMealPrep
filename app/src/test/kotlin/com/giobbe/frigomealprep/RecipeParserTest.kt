package com.giobbe.frigomealprep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeParserTest {

    @Test
    fun `parse extracts name and ingredients from @graph recipe`() {
        val html = """
            <html><head><title>Fallback Title</title></head><body>
            <script type="application/ld+json">
            {
              "@context": "https://schema.org",
              "@graph": [
                { "@type": "Organization", "name": "Il Sito" },
                {
                  "@type": "Recipe",
                  "name": "Lasagna alla bolognese",
                  "recipeIngredient": ["500 g di lasagne", "800 g di carne macinata", "1 L di besciamella"]
                }
              ]
            }
            </script>
            </body></html>
        """.trimIndent()

        val recipe = RecipeParser.parse(html)
        assertEquals("Lasagna alla bolognese", recipe?.title)
        assertEquals(
            listOf("500 g di lasagne", "800 g di carne macinata", "1 L di besciamella"),
            recipe?.ingredients
        )
    }

    @Test
    fun `parse handles a plain recipe object without graph`() {
        val html = """
            <html><head><title>Pizza</title></head><body>
            <script type="application/ld+json">
            {
              "@context": "https://schema.org",
              "@type": "Recipe",
              "name": "Pizza margherita",
              "recipeIngredient": ["impasto", "pomodoro", "mozzarella", "basilico"]
            }
            </script>
            </body></html>
        """.trimIndent()

        val recipe = RecipeParser.parse(html)
        assertEquals("Pizza margherita", recipe?.title)
        assertEquals(4, recipe?.ingredients?.size)
    }

    @Test
    fun `parse falls back to html title when name missing`() {
        val html = """
            <html><head><title>Risotto allo zafferano</title></head><body>
            <script type="application/ld+json">
            { "@type": "Recipe", "recipeIngredient": ["riso", "zafferano"] }
            </script>
            </body></html>
        """.trimIndent()

        val recipe = RecipeParser.parse(html)
        assertEquals("Risotto allo zafferano", recipe?.title)
        assertEquals(2, recipe?.ingredients?.size)
    }

    @Test
    fun `parse returns null when no recipe present`() {
        val html = "<html><head><title>Not a recipe</title></head><body><p>ciao</p></body></html>"
        assertNull(RecipeParser.parse(html))
    }

    @Test
    fun `parse ignores invalid json blocks and finds the valid one`() {
        val html = """
            <html><head><title>Torta</title></head><body>
            <script type="application/ld+json">{ invalid json !!! </script>
            <script type="application/ld+json">
            { "@type": "Recipe", "name": "Torta di mele", "recipeIngredient": ["mele", "farina"] }
            </script>
            </body></html>
        """.trimIndent()

        val recipe = RecipeParser.parse(html)
        assertEquals("Torta di mele", recipe?.title)
    }

    @Test
    fun `parse detects recipe via @type even without ingredients`() {
        val html = """
            <html><head><title>Uova strapazzate</title></head><body>
            <script type="application/ld+json">
            { "@type": "Recipe", "name": "Uova strapazzate" }
            </script>
            </body></html>
        """.trimIndent()

        val recipe = RecipeParser.parse(html)
        assertEquals("Uova strapazzate", recipe?.title)
        assertTrue(recipe?.ingredients?.isEmpty() == true)
    }
}
