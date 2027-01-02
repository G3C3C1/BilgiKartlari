package com.alge.quickcard

import androidx.annotation.DrawableRes

/** Konu listesindeki yıldızın içeriği: dönemi simgeleyen yıl ya da ikon. */
data class TopicStyle(
    val label: String? = null,
    @DrawableRes val icon: Int? = null,
    /** Kayıt anahtarı olan konu adı değişmeden ekranda farklı yazmak için. */
    val title: String? = null
) {
    companion object {
        private val styles = mapOf(
            "İslamiyet öncesi Türk tarihi" to TopicStyle("MÖ"),
            "İlk Türk İslam devletleri" to TopicStyle("751"), // Talas Savaşı
            "Anadolu Türkiye Selçuklu Devleti" to TopicStyle("1071"), // Malazgirt
            CardTopic.OSMANLI_PARENT_NAME to TopicStyle("1299"),
            "Osmanlı Devleti kültürü ve medeniyeti" to TopicStyle(icon = R.drawable.ic_topic_culture),
            "Osmanlı Devleti kuruluş dönemi" to TopicStyle("1299"),
            "Osmanlı Devleti yükselme dönemi" to TopicStyle("1453"), // İstanbul'un fethi
            "Osmanlı Devleti duraklama dönemi" to TopicStyle("1579"), // Sokullu'nun ölümü
            "Osmanlı Devleti gerileme dönemi" to TopicStyle("1699"), // Karlofça
            "Osmanlı Devleti dağılma dönemi" to TopicStyle("1792"), // Yaş
            "20. yüzyıl başlarında Osmanlı Devleti" to TopicStyle("1911"), // Trablusgarp
            "Mondros Ateşkes Antlaşması ve ilk işgaller" to TopicStyle("1918"),
            "Milli Mücadele hazırlık dönemi" to TopicStyle("1919"), // Samsun'a çıkış
            "I. TBMM dönemi ve gelişmeler" to TopicStyle("1920"),
            "Milli Mücadele muharebe dönemi" to TopicStyle("1921"), // İnönü, Sakarya
            CardTopic.ATATURK_PARENT_NAME to TopicStyle("1923"),
            "Atatürk'ün hayatı" to TopicStyle("1881"),
            "Atatürk dönemi iç politika" to TopicStyle("1923"),
            "Atatürk ilkeleri" to TopicStyle("1937"), // ilkelerin anayasaya girişi
            "Atatürk inkılapları" to TopicStyle("1922"), // saltanatın kaldırılması
            "Atatürk dönemi Türk dış politika" to TopicStyle("1923"), // Lozan
            "Cumhuriyet dönemi kültür ve medeniyeti" to TopicStyle(icon = R.drawable.ic_topic_arts),
            "20. yüzyıl başlarında dünya" to TopicStyle("1914"),
            "II. Dünya Savaşı" to TopicStyle("1939"),
            "Soğuk Savaş dönemi" to TopicStyle("1947"), // Truman Doktrini
            "Yumuşama dönemi" to TopicStyle("1969"), // SALT görüşmeleri
            "Küreselleşen dünya" to TopicStyle("1991") // SSCB'nin dağılması
        )

        fun of(topicName: String): TopicStyle =
            styles[topicName] ?: TopicStyle(label = topicName.take(1))
    }
}
