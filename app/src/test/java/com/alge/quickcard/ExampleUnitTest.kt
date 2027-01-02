package com.alge.quickcard

import org.junit.Test

import org.junit.Assert.*
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun repositoryContainsUsableFlashcards() {
        assertTrue(CardRepository.allCards.isNotEmpty())
        assertTrue(CardRepository.allCards.all { card ->
            card.question.isNotBlank() &&
                card.answer.isNotBlank() &&
                card.topic.isNotBlank()
        })
    }

    @Test
    fun topicsFollowRequestedOrderAndKeepExistingCardsAccessible() {
        assertEquals(
            listOf(
                "İslamiyet öncesi Türk tarihi",
                "İlk Türk İslam devletleri",
                "Anadolu Türkiye Selçuklu Devleti",
                "Osmanlı Devleti kültürü ve medeniyeti",
                "Osmanlı Devleti kuruluş dönemi",
                "Osmanlı Devleti yükselme dönemi",
                "Osmanlı Devleti duraklama dönemi",
                "Osmanlı Devleti gerileme dönemi",
                "Osmanlı Devleti dağılma dönemi",
                "20. yüzyıl başlarında Osmanlı Devleti",
                "Mondros Ateşkes Antlaşması ve ilk işgaller",
                "Milli Mücadele hazırlık dönemi",
                "I. TBMM dönemi ve gelişmeler",
                "Milli Mücadele muharebe dönemi",
                "Atatürk'ün hayatı",
                "Atatürk dönemi iç politika",
                "Atatürk ilkeleri",
                "Atatürk inkılapları",
                "Atatürk dönemi Türk dış politika",
                "Cumhuriyet dönemi kültür ve medeniyeti",
                "20. yüzyıl başlarında dünya",
                "II. Dünya Savaşı",
                "Soğuk Savaş dönemi",
                "Yumuşama dönemi",
                "Küreselleşen dünya"
            ),
            CardRepository.topics.map { it.name }
        )
        assertTrue(CardRepository.cardsForTopic("Anadolu Türkiye Selçuklu Devleti").isNotEmpty())
        assertTrue(CardRepository.cardsForTopic("20. yüzyıl başlarında Osmanlı Devleti").isNotEmpty())
        assertTrue(CardRepository.cardsForTopic("II. Dünya Savaşı").isNotEmpty())
    }

    @Test
    fun ottomanTopicsAreGroupedAfterAnatolianSeljukTopic() {
        assertEquals(
            listOf(
                "İslamiyet öncesi Türk tarihi",
                "İlk Türk İslam devletleri",
                "Anadolu Türkiye Selçuklu Devleti",
                "Osmanlı",
                "Mondros Ateşkes Antlaşması ve ilk işgaller",
                "Milli Mücadele hazırlık dönemi",
                "I. TBMM dönemi ve gelişmeler",
                "Milli Mücadele muharebe dönemi",
                "Atatürk Dönemi",
                "20. yüzyıl başlarında dünya",
                "II. Dünya Savaşı",
                "Soğuk Savaş dönemi",
                "Yumuşama dönemi",
                "Küreselleşen dünya"
            ),
            CardRepository.mainTopics.map { it.name }
        )
        assertEquals(
            listOf(
                "Osmanlı Devleti kültürü ve medeniyeti",
                "Osmanlı Devleti kuruluş dönemi",
                "Osmanlı Devleti yükselme dönemi",
                "Osmanlı Devleti duraklama dönemi",
                "Osmanlı Devleti gerileme dönemi",
                "Osmanlı Devleti dağılma dönemi",
                "20. yüzyıl başlarında Osmanlı Devleti"
            ),
            CardRepository.subtopics(CardTopic.OSMANLI_PARENT_NAME).map { it.name }
        )
        assertEquals(
            listOf(
                "Atatürk'ün hayatı",
                "Atatürk dönemi iç politika",
                "Atatürk ilkeleri",
                "Atatürk inkılapları",
                "Atatürk dönemi Türk dış politika",
                "Cumhuriyet dönemi kültür ve medeniyeti"
            ),
            CardRepository.subtopics(CardTopic.ATATURK_PARENT_NAME).map { it.name }
        )
    }

    @Test
    fun cardsStayInTheirOriginalTopicFiles() {
        val ottomanCards = CardRepository.cardsForTopic("20. yüzyıl başlarında Osmanlı Devleti")
        val mondrosCards = CardRepository.cardsForTopic("Mondros Ateşkes Antlaşması ve ilk işgaller")
        val preparationCards = CardRepository.cardsForTopic("Milli Mücadele hazırlık dönemi")

        assertTrue(ottomanCards.any { it.question.contains("Trablusgarp") })
        assertFalse(ottomanCards.any { it.question.contains("Mondros Ateşkes Antlaşması") })
        assertTrue(mondrosCards.any { it.question.contains("Mondros Ateşkes Antlaşması") })
        assertTrue(mondrosCards.any { it.question.contains("Yararlı cemiyetler") })
        assertFalse(preparationCards.any { it.question.contains("Yararlı cemiyetler") })
        assertTrue(
            listOf(
                "20. yüzyıl başlarında Osmanlı Devleti",
                "Mondros Ateşkes Antlaşması ve ilk işgaller"
            ).all { topicName ->
                CardRepository.cardsForTopic(topicName).all { it.topic == topicName }
            }
        )
    }

    @Test
    fun reviewIntervalsGrowForKnownCardsAndResetForUnknownCards() {
        assertEquals(1, ReviewScheduler.intervalDays(1, known = true))
        assertEquals(3, ReviewScheduler.intervalDays(2, known = true))
        assertEquals(7, ReviewScheduler.intervalDays(3, known = true))
        assertEquals(60, ReviewScheduler.intervalDays(20, known = true))
        assertEquals(1, ReviewScheduler.intervalDays(5, known = false))
    }

    @Test
    fun studyStreakChangesAtMostOncePerDayAndResetsAfterGap() {
        val today = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 2, 12, 0, 0)
        }.timeInMillis
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        val twoDaysAgo = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -2)
        }.timeInMillis

        assertEquals(4, ReviewScheduler.streakAfterStudy(3, ReviewScheduler.dateKey(yesterday), today))
        assertEquals(3, ReviewScheduler.streakAfterStudy(3, ReviewScheduler.dateKey(today), today))
        assertEquals(1, ReviewScheduler.streakAfterStudy(3, ReviewScheduler.dateKey(twoDaysAgo), today))
    }

    @Test
    fun nextReviewIsScheduledAtLocalMidnight() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 2, 15, 30, 45)
        }.timeInMillis
        val expected = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals(expected, ReviewScheduler.dueAtMillis(now, 1))
    }

    @Test
    fun everyTopicHasItsOwnStarContent() {
        (CardRepository.topics + CardRepository.mainTopics).forEach { topic ->
            val style = TopicStyle.of(topic.name)
            assertTrue(topic.name, style.icon != null || style.label!!.length > 1)
        }
    }
}
