package com.giobbe.frigomealprep

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityInstrumentedTest {

    @Test
    fun appPackageIsCorrect() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertEquals("com.giobbe.frigomealprep", context.packageName)
    }
}
