package uz.neopulsar.qarzbook.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import uz.neopulsar.qarzbook.MainActivity

/** Creates only its own fixtures through the UI; never resets or seeds the production database. */
class LedgerFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitText(text: String) {
        try {
            compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (error: Throwable) {
            screenshot("failure")
            throw AssertionError("Missing: $text\n" + compose.onRoot().printToString(), error)
        }
    }
    private fun tap(text: String) = compose.onNode(hasText(text) and hasClickAction()).performClick()
    private fun scrollTap(text: String) = compose.onAllNodes(hasText(text) and hasClickAction()).onLast().performScrollTo().performClick()
    private fun submitPayment() {
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitForIdle()
        android.os.SystemClock.sleep(350)
        compose.onNodeWithTag("repayment-submit").performScrollTo().performClick()
    }
    private fun amount() = compose.onNode(hasSetTextAction() and hasText("Amount"))
    private fun screenshot(name: String) {
        compose.waitForIdle()
        captureReviewScreenshot(name)
    }

    @Test fun createBorrowedDebtValidateRepayEditAndSettle() {
        try {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() || compose.onAllNodesWithText("Borrow Money").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) tap("Skip")
        awaitText("Borrow Money")
        screenshot("01-home-empty")
        tap("Borrow Money")
        awaitText("I borrowed")
        compose.onNodeWithText("I borrowed").assertIsSelected()
        scrollTap("New person")
        awaitText("Name")
        val name = "Review Person ${System.currentTimeMillis() % 100000}"
        compose.onNode(hasSetTextAction() and hasText("Name")).performTextInput(name)
        compose.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()
        awaitText(name)
        amount().performScrollTo().performTextInput("2500000")
        compose.activityRule.scenario.recreate()
        awaitText(name)
        amount().assertTextContains("2500000")
        screenshot("02-new-debt")
        scrollTap("Save")
        awaitText("Payment history")
        compose.onNodeWithText("0% repaid").assertExists()
        screenshot("03-debt-detail")
        scrollTap("Record repayment")
        awaitText("25%")
        amount().performTextInput("3000000")
        submitPayment()
        awaitText("The amount is larger than the remaining balance.")
        amount().performTextReplacement("700000")
        compose.activityRule.scenario.recreate()
        awaitText("Balance after this payment")
        amount().assertTextContains("700000")
        screenshot("04-repayment-preview")
        submitPayment()
        awaitText("28% repaid")
        // Edit a real payment, and check that derived balances/progress update.
        compose.onNodeWithText("Payment history").performScrollTo()
        compose.onAllNodesWithContentDescription("Edit").onLast().performScrollTo().performClick()
        awaitText("Edit repayment")
        amount().performTextReplacement("500000")
        submitPayment()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Edit repayment").fetchSemanticsNodes().isEmpty() }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        awaitText("20% repaid")
        scrollTap("Mark as settled")
        awaitText("Settle this debt?")
        compose.onNode(hasText("Mark as settled") and hasAnyAncestor(isDialog())).performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        awaitText("All settled")
        compose.onNodeWithText("All settled").performScrollTo()
        screenshot("05-settled")
        compose.onNodeWithContentDescription("Back").performClick()
        awaitText("Borrow Money")
        tap("Debts")
        awaitText("Any status")
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.onNodeWithTag("ledger-list").performScrollToIndex(2)
        compose.onNodeWithTag("status-filters").performScrollToIndex(4)
        compose.onNode(hasText("Settled") and isSelectable()).performClick()
        compose.onNode(hasText("Settled") and isSelectable()).assertIsSelected()
        awaitText("1 debt")
        compose.onNodeWithTag("ledger-list").performScrollToIndex(5)
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(name) and hasClickAction() and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasText(name) and hasClickAction() and !hasSetTextAction()).assertIsDisplayed()
        screenshot("06-ledger")
        tap("Insights")
        awaitText("Your money, in perspective")
        screenshot("07-insights")
        tap("People")
        compose.waitUntil(10_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(name) and hasClickAction() and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasText(name) and hasClickAction() and !hasSetTextAction()).performClick()
        awaitText("Add debt")
        screenshot("08-person")
        // Clean up only this test's person and debt, using the explicit cascade confirmation.
        compose.onNodeWithContentDescription("Delete").performClick()
        awaitText("Delete $name?")
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Add person").fetchSemanticsNodes().isNotEmpty() }
        tap("Home")
        awaitText("Borrow Money")
        compose.onNodeWithContentDescription("Settings").performClick()
        awaitText("Your private space")
        screenshot("13-settings")
        tap("Theme")
        tap("Dark")
        compose.onNodeWithText("Dark").assertIsSelected()
        screenshot("14-appearance-dark")
        compose.onNodeWithContentDescription("Back").performClick()
        tap("General")
        tap("Oʻzbekcha (Latin)")
        awaitText("Til")
        screenshot("15-settings-uzbek")
        compose.onNodeWithContentDescription("Ortga").performClick()
        compose.onNodeWithContentDescription("Ortga").performClick()
        awaitText("Pul olish")
        screenshot("16-home-dark-uzbek")
        compose.onNodeWithContentDescription("Sozlamalar").performClick()
        tap("Umumiy")
        tap("English")
        awaitText("Language")
        compose.onNodeWithContentDescription("Back").performClick()
        tap("Theme")
        tap("System")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        } catch (error: Throwable) {
            screenshot("failure")
            throw error
        }
    }
}
