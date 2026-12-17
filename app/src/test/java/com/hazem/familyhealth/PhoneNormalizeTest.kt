package com.hazem.familyhealth

import com.hazem.familyhealth.data.directory.Phones
import org.junit.Assert.assertEquals
import org.junit.Test

/** صيغة الرقم الواحدة قبل الحفظ. */
class PhoneNormalizeTest {

    @Test fun mobileLocal() = assertEquals("01001234567", Phones.normalize("01001234567"))

    @Test fun landlineLocal() = assertEquals("0226950980", Phones.normalize("0226950980"))

    @Test fun internationalPlus() = assertEquals("01001234567", Phones.normalize("+20 100 123 4567"))

    @Test fun internationalDoubleZero() = assertEquals("01001234567", Phones.normalize("0020 100 123 4567"))

    @Test fun spacedAndDashed() = assertEquals("0226950980", Phones.normalize("02-2695-0980"))

    @Test fun whatsappStyle() = assertEquals("01001234567", Phones.normalize("+201001234567"))
}
