package com.example

import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.test.core.app.ApplicationProvider
import com.example.data.KeyboardSettings
import com.example.data.TashkeelMode
import com.example.engine.TashkeelEngine
import com.example.ime.ImeStateController
import com.example.ime.KeyAction
import com.example.ime.KeyboardLayoutMode
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImeStateControllerTest {

  @Test
  fun instantPerCharModeTashkeelsWordInPlaceWithoutFlicker() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val editText = EditText(context)
    val ic = editText.onCreateInputConnection(EditorInfo())!!
    val controller = ImeStateController().apply {
      setEngine(engine)
      updateSettings(
        KeyboardSettings(
          autoTashkeelEnabled = true,
          tashkeelMode = TashkeelMode.INSTANT_PER_CHAR,
        )
      )
      onStartInput(EditorInfo())
    }

    for (ch in listOf("ذ", "ه", "ب", " ")) {
      if (ch == " ") {
        controller.onKeyAction(KeyAction.Space, ic)
      } else {
        controller.onKeyAction(KeyAction.Text(ch, isArabicWordPart = true), ic)
      }
    }
    assertEquals("ذَهَبَ ", editText.text.toString())

    for (ch in listOf("ا", "ل", "ط", "ا", "ل", "ب")) {
      controller.onKeyAction(KeyAction.Text(ch, isArabicWordPart = true), ic)
    }
    assertEquals("ذَهَبَ الطَّالِبِ", editText.text.toString())
  }

  @Test
  fun onSpaceCompletionModeTashkeelsWhenSpacePressed() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val editText = EditText(context)
    val ic = editText.onCreateInputConnection(EditorInfo())!!
    val controller = ImeStateController().apply {
      setEngine(engine)
      updateSettings(
        KeyboardSettings(
          autoTashkeelEnabled = true,
          tashkeelMode = TashkeelMode.ON_SPACE_COMPLETION,
        )
      )
      onStartInput(EditorInfo())
    }

    for (ch in listOf("ك", "ت", "ب")) {
      controller.onKeyAction(KeyAction.Text(ch, isArabicWordPart = true), ic)
    }
    // Before space: plain letters
    assertEquals("كتب", editText.text.toString())

    controller.onKeyAction(KeyAction.Space, ic)
    // After space: contextual diacritized word + space
    assertEquals("كَتَبَ ", editText.text.toString())
  }

  @Test
  fun backspaceUpdatesComposingWordAndLanguageSwitchWorks() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val editText = EditText(context)
    val ic = editText.onCreateInputConnection(EditorInfo())!!
    val controller = ImeStateController().apply {
      setEngine(engine)
      onStartInput(EditorInfo())
    }

    controller.onKeyAction(KeyAction.Text("ذ", true), ic)
    controller.onKeyAction(KeyAction.Text("ه", true), ic)
    controller.onKeyAction(KeyAction.Text("ب", true), ic)
    assertTrue(editText.text.toString().isNotEmpty())

    controller.onKeyAction(KeyAction.Backspace, ic)
    controller.onKeyAction(KeyAction.Backspace, ic)
    controller.onKeyAction(KeyAction.Backspace, ic)
    assertEquals("", editText.text.toString())

    controller.onKeyAction(KeyAction.SwitchLanguage, ic)
    assertEquals(KeyboardLayoutMode.ENGLISH, controller.uiState.value.layoutMode)
    controller.onKeyAction(KeyAction.SwitchLanguage, ic)
    assertEquals(KeyboardLayoutMode.ARABIC, controller.uiState.value.layoutMode)
  }

  companion object {
    private lateinit var engine: TashkeelEngine

    @JvmStatic
    @BeforeClass
    fun setup() {
      val candidates =
        listOf(
          File("src/main/assets/TashkeelKitab.ttf"),
          File("app/src/main/assets/TashkeelKitab.ttf"),
        )
      val fontFile =
        candidates.firstOrNull { it.exists() }
          ?: error("TashkeelKitab.ttf not found")
      engine = fontFile.inputStream().use { TashkeelEngine.fromStream(it) }
    }
  }
}
