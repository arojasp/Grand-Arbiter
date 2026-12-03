package es.alejandro.grandarbiter.domain.quickrefs

import es.alejandro.grandarbiter.domain.model.quickrefs.RuleSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleSummaryTest {

    private fun s(vararg n: String) = RuleSummary.of(n.toList())

    @Test fun one() = assertEquals("613.1", s("613.1"))
    @Test fun twoInARow_staySeparate() = assertEquals("613.1, 613.2", s("613.1", "613.2"))
    @Test fun threeInARow_areARange() = assertEquals("613.1–613.3", s("613.1", "613.2", "613.3"))
    @Test fun aGap_endsTheRange() = assertEquals("613.1–613.3, 613.5", s("613.1", "613.2", "613.3", "613.5"))

    @Test fun builtInReferences() {
        assertEquals("613.1–613.4, 613.6–613.8", s("613.1", "613.2", "613.3", "613.4", "613.6", "613.7", "613.8"))
        assertEquals("601.2, 601.3, 601.6", s("601.2", "601.3", "601.6"))
        assertEquals(
            "707.2, 707.3, 707.5, 707.6, 707.8, 707.9, 708.10",
            s("707.2", "707.3", "707.5", "707.6", "707.8", "707.9", "708.10"),
        )
    }

    @Test fun documentOrder_notTheJudgesOrder() = assertEquals("613.1–613.3", s("613.3", "613.1", "613.2"))
    @Test fun numbersSortAsNumbers() = assertEquals("613.9, 613.10, 614.1", s("614.1", "613.10", "613.9"))
    @Test fun rangeAcrossTen() = assertEquals("613.9–613.11", s("613.11", "613.9", "613.10"))
    @Test fun noRangeAcrossRules() = assertEquals("707.8, 707.9, 708.1", s("707.8", "707.9", "708.1"))
    @Test fun subrulesStandAlone() = assertEquals("613.1, 613.1a, 613.1b, 613.2", s("613.1a", "613.2", "613.1", "613.1b"))
    @Test fun duplicatesCountOnce() = assertEquals("603.2", s("603.2", "603.2"))
    @Test fun ipgAndMtrNumbers() = assertEquals("2.1–2.3, 3.1", s("3.1", "2.2", "2.1", "2.3"))
    @Test fun wholeRules() = assertEquals("613–615", s("615", "613", "614"))
    @Test fun empty() = assertEquals("", s())
}
