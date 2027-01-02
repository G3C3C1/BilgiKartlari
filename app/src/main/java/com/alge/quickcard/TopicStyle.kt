package com.alge.quickcard

import androidx.annotation.DrawableRes

/** Konu listesindeki mührün içindeki, döneme ait simge ve konunun ekranda görünen adı. */
data class TopicStyle(
    val label: String? = null,
    @DrawableRes val icon: Int? = null,
    /** Kayıt anahtarı olan konu adı değişmeden ekranda farklı yazmak için. */
    val title: String? = null
) {
    companion object {
        private val styles = mapOf(
            "İslamiyet öncesi Türk tarihi" to TopicStyle(icon = R.drawable.ic_topic_tamga), // runik harf / tamga
            "İlk Türk İslam devletleri" to TopicStyle(icon = R.drawable.ic_topic_crescent),
            "Anadolu Türkiye Selçuklu Devleti" to TopicStyle(icon = R.drawable.ic_topic_seljuk), // Selçuklu yıldızı
            CardTopic.OSMANLI_PARENT_NAME to TopicStyle(icon = R.drawable.ic_topic_tugra), // tuğra
            "Osmanlı Devleti kültürü ve medeniyeti" to TopicStyle(icon = R.drawable.ic_topic_culture),
            "Osmanlı Devleti kuruluş dönemi" to TopicStyle(icon = R.drawable.ic_topic_kayi), // Kayı boyu damgası
            "Osmanlı Devleti yükselme dönemi" to TopicStyle(icon = R.drawable.ic_topic_castle), // İstanbul'un fethi
            "Osmanlı Devleti duraklama dönemi" to TopicStyle(icon = R.drawable.ic_topic_hourglass),
            "Osmanlı Devleti gerileme dönemi" to TopicStyle(icon = R.drawable.ic_topic_tulip), // Lale Devri
            "Osmanlı Devleti dağılma dönemi" to TopicStyle(icon = R.drawable.ic_topic_script), // Tanzimat Fermanı
            "20. yüzyıl başlarında Osmanlı Devleti" to TopicStyle(icon = R.drawable.ic_topic_train), // Hicaz Demiryolu
            "Mondros Ateşkes Antlaşması ve ilk işgaller" to TopicStyle(icon = R.drawable.ic_topic_anchor), // bir zırhlıda imzalandı
            "Milli Mücadele hazırlık dönemi" to TopicStyle(icon = R.drawable.ic_topic_ship), // Bandırma Vapuru
            "I. TBMM dönemi ve gelişmeler" to TopicStyle(icon = R.drawable.ic_topic_parliament),
            "Milli Mücadele muharebe dönemi" to TopicStyle(icon = R.drawable.ic_topic_swords),
            CardTopic.ATATURK_PARENT_NAME to TopicStyle(icon = R.drawable.ic_topic_flag),
            "Atatürk'ün hayatı" to TopicStyle(icon = R.drawable.ic_topic_biography),
            "Atatürk dönemi iç politika" to TopicStyle(icon = R.drawable.ic_topic_podium),
            "Atatürk ilkeleri" to TopicStyle(icon = R.drawable.ic_topic_torch),
            "Atatürk inkılapları" to TopicStyle(icon = R.drawable.ic_topic_school),
            "Atatürk dönemi Türk dış politika" to TopicStyle(icon = R.drawable.ic_topic_handshake),
            "Cumhuriyet dönemi kültür ve medeniyeti" to TopicStyle(icon = R.drawable.ic_topic_arts),
            "20. yüzyıl başlarında dünya" to TopicStyle(icon = R.drawable.ic_topic_world),
            "II. Dünya Savaşı" to TopicStyle(icon = R.drawable.ic_topic_tank),
            "Soğuk Savaş dönemi" to TopicStyle(icon = R.drawable.ic_topic_snowflake),
            "Yumuşama dönemi" to TopicStyle(icon = R.drawable.ic_topic_peace),
            "Küreselleşen dünya" to TopicStyle(icon = R.drawable.ic_topic_network)
        )

        fun of(topicName: String): TopicStyle =
            styles[topicName] ?: TopicStyle(label = topicName.take(1))
    }
}
