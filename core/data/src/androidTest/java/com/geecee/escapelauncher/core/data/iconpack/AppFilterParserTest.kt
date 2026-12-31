package com.geecee.escapelauncher.core.data.iconpack

import android.util.Xml
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device, as unit tests have no XML parser */
@RunWith(AndroidJUnit4::class)
class AppFilterParserTest {
    private fun parse(xml: String) =
        parseAppFilter(Xml.newPullParser().apply { setInput(xml.reader()) })
            .mapKeys { (component, _) -> component.flattenToString() }

    @Test
    fun readsWhichImageBelongsToWhichApp() {
        val icons = parse(
            """
            <resources>
                <iconback img1="back" />
                <item component="ComponentInfo{com.mail/com.mail.Main}" drawable="mail" />
                <item component="ComponentInfo{com.phone/.Dialer}" drawable="phone" />
            </resources>
            """
        )

        assertEquals(mapOf("com.mail/com.mail.Main" to "mail", "com.phone/com.phone.Dialer" to "phone"), icons)
    }

    @Test
    fun skipsItemsItCantUse() {
        val icons = parse(
            """
            <resources>
                <item component=":BROWSER" drawable="browser" />
                <item component="ComponentInfo{com.mail/com.mail.Main}" />
                <item drawable="nothing" />
                <item component="ComponentInfo{com.phone/com.phone.Dialer}" drawable="phone" />
            </resources>
            """
        )

        assertEquals(mapOf("com.phone/com.phone.Dialer" to "phone"), icons)
    }

    @Test
    fun keepsTheFirstImage_whenAnAppIsListedTwice() {
        val icons = parse(
            """
            <resources>
                <item component="ComponentInfo{com.mail/com.mail.Main}" drawable="mail" />
                <item component="ComponentInfo{com.mail/com.mail.Main}" drawable="mail_alt" />
            </resources>
            """
        )

        assertEquals(mapOf("com.mail/com.mail.Main" to "mail"), icons)
    }

    @Test
    fun keepsWhatItReadBeforeAMistakeInTheFile() {
        val icons = parse(
            """<resources><item component="ComponentInfo{com.mail/com.mail.Main}" drawable="mail" /><item </resources>"""
        )

        assertEquals(mapOf("com.mail/com.mail.Main" to "mail"), icons)
    }
}
