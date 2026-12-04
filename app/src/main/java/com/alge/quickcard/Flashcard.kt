package com.alge.quickcard

import com.alge.quickcard.cards.*

data class Flashcard(
    val question: String,
    val answer: String,
    val topic: String
)

data class CardTopic(
    val name: String,
    val cards: List<Flashcard>,
    val parentName: String? = null
) {
    companion object {
        const val OSMANLI_PARENT_NAME = "Osmanlı"
        const val ATATURK_PARENT_NAME = "Atatürk Dönemi"
    }
}

object CardRepository {
    val topics: List<CardTopic> = listOf(
        IslamiyetOncesiTurkTarihiKartlari.topic,
        IlkTurkIslamDevletleriKartlari.topic,
        AnadoluSelcukluDevletiKartlari.topic,
        OsmanliKulturVeMedeniyetKartlari.topic,
        OsmanliKurulusDonemiKartlari.topic,
        OsmanliYukselmeDonemiKartlari.topic,
        OsmanliDuraklamaDonemiKartlari.topic,
        OsmanliGerilemeDonemiKartlari.topic,
        OsmanliDagilmaDonemiKartlari.topic,
        YirminciYuzYilBaslarindaOsmanliDevletiKartlari.topic,
        MondrosAteşkesAntlasmasiVeIlkIsgallerKartlari.topic,
        MilliMucadeleHazirlikDonemiKartlari.topic,
        BirinciTbmmDonemiKartlari.topic,
        MilliMucadeleMuharebeDonemiKartlari.topic,
        AtaturkunHayatiKartlari.topic,
        AtaturkDonemiIcPolitikaKartlari.topic,
        AtaturkIlkeleriKartlari.topic,
        AtaturkInkilaplariKartlari.topic,
        AtaturkDonemiTurkDisPolitikasiKartlari.topic,
        CumhuriyetDonemiKulturVeMedeniyetiKartlari.topic,
        YirminciYuzYilBaslarindaDunyaKartlari.topic,
        IkinciDunyaSavasiKartlari.topic,
        SogukSavasDonemiKartlari.topic,
        YumusamaDonemiKartlari.topic,
        KuresellesenDunyaKartlari.topic
    )

    val allCards: List<Flashcard> = topics.flatMap { it.cards }

    val mainTopics: List<CardTopic>
        get() {
            val result = mutableListOf<CardTopic>()
            val addedParentTopics = mutableSetOf<String>()

            topics.forEach { topic ->
                val parentName = topic.parentName
                if (parentName != null) {
                    if (addedParentTopics.add(parentName)) {
                        val parentCards = topics
                            .filter { it.parentName == parentName }
                            .flatMap { it.cards }
                        result.add(CardTopic(parentName, parentCards))
                    }
                } else {
                    result.add(topic)
                }
            }

            return result
        }

    fun subtopics(parentName: String): List<CardTopic> =
        topics.filter { it.parentName == parentName }

    fun cardsForTopic(topicName: String): List<Flashcard> {
        return topics.firstOrNull { it.name == topicName }?.cards
            ?: mainTopics.firstOrNull { it.name == topicName }?.cards.orEmpty()
    }
}
