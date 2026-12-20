/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedbackTest {
    private val phone = DeviceDetails("iPhone17,3", "iOS 27.2")

    @Test
    fun aProblemReportEndsWithTheVersionAndThePhone() {
        val draft = Feedback.problem("0.1.1 (2)", phone)
        assertEquals(Feedback.ADDRESS, draft.to)
        assertEquals("A problem with Anyversary", draft.subject)
        assertEquals(
            "What happened?\n\n\nWhat did you expect to happen?\n\n\n—\n" +
                "These details help us find the problem. Delete any you’d rather not share.\n" +
                "Anyversary 0.1.1 (2)\niPhone17,3\niOS 27.2",
            draft.body,
        )
    }

    @Test
    fun anIdeaHasNoDetailsAboutThePhone() {
        val draft = Feedback.idea()
        assertEquals("An idea for Anyversary", draft.subject)
        assertEquals("My idea:\n\n\nIf it’s an illustration, what would it show, and what kind of moment is it for?\n", draft.body)
        assertFalse("iOS" in draft.body || "Anyversary " in draft.body)
    }

    @Test
    fun aSuggestionStartsFromWhatWasSearchedFor() {
        assertEquals(
            "My idea: an illustration of “jog”.\n\nWhat would it show, and what kind of moment is it for?\n",
            Feedback.idea("  jog ").body,
        )
        // Blank search: the plain idea.
        assertEquals(Feedback.idea().body, Feedback.idea("   ").body)
    }

    @Test
    fun theMailtoLinkIsEncoded() {
        val link = MailDraft("hi@example.com", "An idea & more?", "Line one\nLine “two” = ok").toMailto()
        assertEquals(
            "mailto:hi@example.com?subject=An%20idea%20%26%20more%3F" +
                "&body=Line%20one%0D%0ALine%20%E2%80%9Ctwo%E2%80%9D%20%3D%20ok",
            link,
        )
    }

    @Test
    fun charactersThatMeanSomethingInALinkAreEncoded() {
        assertEquals("%2B%25%23%F0%9F%8E%82", percentEncode("+%#🎂"))
        // A line break that's already CRLF stays one CRLF.
        val link = MailDraft("hi@example.com", "s", "a\r\nb").toMailto()
        assertTrue(link.endsWith("body=a%0D%0Ab"), link)
    }

    @Test
    fun everyFeedbackLinkIsOneLineWithNoSpacesAndGoesToTheAddress() {
        for (draft in listOf(Feedback.problem("0.1.1 (2)", phone), Feedback.idea(), Feedback.idea("new baby & us"))) {
            val link = draft.toMailto()
            assertTrue(link.startsWith("mailto:${Feedback.ADDRESS}?subject="), link)
            assertFalse(link.any { it.isWhitespace() }, link)
            // Plain ASCII, so iOS's NSURL takes it as it is.
            assertTrue(link.all { it.code in 0x21..0x7E }, link)
            // Line breaks are CRLF, never a bare LF.
            assertFalse("%0A" in link.replace("%0D%0A", ""), link)
            // Only the subject and body parameters: an & in the text can't start another.
            assertEquals(2, link.substringAfter('?').split('&').size, link)
        }
    }
}
