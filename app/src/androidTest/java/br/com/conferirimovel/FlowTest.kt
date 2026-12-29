package br.com.conferirimovel

import android.content.res.Configuration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun waitText(label: String) {
        rule.waitUntil(10000) {
            rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun press(label: String) {
        waitText(label)
        rule.onNodeWithText(label).performScrollTo().performClick()
    }

    @Test fun statusBarMatchesThemeAfterRecreation() {
        fun verifyStatusBar() {
            waitText("Nova vistoria")
            rule.waitUntil(10000) {
                rule.onAllNodesWithText("Aguarde…").fetchSemanticsNodes().isEmpty()
            }
            rule.waitForIdle()
            rule.activityRule.scenario.onActivity { activity ->
                val nightMode = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                val window = activity.window
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                assertEquals("Ícones escuros apenas no tema claro",
                    nightMode != Configuration.UI_MODE_NIGHT_YES, controller.isAppearanceLightStatusBars)
            }
        }
        verifyStatusBar()
        rule.activityRule.scenario.recreate()
        verifyStatusBar()
    }

    @Test fun invalidPastedDateIsNotSilentlyShortened() {
        press("Nova vistoria")
        rule.onNodeWithText("Identificação do imóvel").performTextInput("Exemplo")
        rule.onNodeWithText("Prazo (DD/MM/AAAA)").performTextInput("01/04/2026abc")
        press("Criar vistoria")
        waitText("Use uma data válida, como 15/01/2027.")
    }

    @Test fun newInspectionAndDispute() {
        press("Nova vistoria")
        val property = "Teste " + freshId().take(6)
        rule.onNodeWithText("Identificação do imóvel").performTextInput(property)
        press("Criar vistoria")
        press("Adicionar cômodo")
        rule.onNodeWithText("Nome do cômodo").performTextInput("Cozinha")
        rule.onNodeWithText("Adicionar").performClick()
        press("Cozinha")
        press("Paredes")
        press("Avaria")
        press("Diverge do laudo")
        press("Salvar e continuar")
        waitText("Descreva o que diverge do laudo.")
        rule.onNodeWithText("O que você encontrou?").performTextInput("Trinca ao lado da janela.")
        press("Salvar e continuar")
        waitText("Pisos")
        rule.activityRule.scenario.recreate()
        waitText("Pisos")
    }
}
