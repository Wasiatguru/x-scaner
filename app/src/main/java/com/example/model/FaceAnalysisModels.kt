package com.example.model

enum class FaceShapeType(
    val displayName: String,
    val shortTitle: String,
    val summary: String,
    val traits: List<String>,
    val manualIndicators: String,
    val teacherApproach: String
) {
    OVAL(
        displayName = "Bentuk Oval",
        shortTitle = "Oval",
        summary = "Supel, luwes, dan sangat mudah menyesuaikan diri dengan lingkungan kelas baru.",
        traits = listOf(
            "Mudah bergaul dan cepat akrab dengan teman baru",
            "Fleksibel menghadapi perubahan jadwal atau tugas kelompok",
            "Komunikatif dan responsif dalam diskusi kelas"
        ),
        manualIndicators = "Panjang wajah lebih besar dari lebar pipi; dahi sedikit lebih lebar dari dagu yang membulat halus.",
        teacherApproach = "Libatkan sebagai jembatan kolaborasi antarkelompok atau penyambut siswa baru agar suasana kelas cair."
    ),
    BULAT(
        displayName = "Bentuk Bulat",
        shortTitle = "Bulat",
        summary = "Ramah, damai, penuh kasih sayang, dan menjadi pendengar yang baik bagi teman-temannya.",
        traits = listOf(
            "Hangat, empatik, dan menjaga keharmonisan kelas",
            "Sabar mendengarkan pendapat atau keluhan teman",
            "Nyaman bekerja dalam suasana belajar yang suportif"
        ),
        manualIndicators = "Lebar tulang pipi hampir seimbang dengan panjang wajah; garis rahang dan dagu melengkung lembut tanpa sudut tajam.",
        teacherApproach = "Berikan umpan balik dengan nada hangat serta dorong siswa untuk berani menyuarakan gagasannya secara bergantian."
    ),
    PERSEGI(
        displayName = "Bentuk Persegi",
        shortTitle = "Persegi",
        summary = "Memiliki kepercayaan diri tinggi, berani mengambil keputusan, dan berjiwa kepemimpinan menonjol.",
        traits = listOf(
            "Tegas dan berani mengambil inisiatif di kelompok",
            "Berorientasi pada aksi dan target tugas yang jelas",
            "Tahan uji saat menghadapi tantangan presentasi"
        ),
        manualIndicators = "Dahi, tulang pipi, dan rahang memiliki lebar yang hampir sejajar dengan sudut rahang yang tegas.",
        teacherApproach = "Percayakan peran koordinator proyek atau ketua diskusi, sekaligus latih keterampilan mendengar pendapat teman."
    ),
    HATI(
        displayName = "Bentuk Hati",
        shortTitle = "Hati",
        summary = "Sangat intuitif, sensitif terhadap perasaan orang lain, dan memiliki jiwa kreatif tinggi.",
        traits = listOf(
            "Peka terhadap dinamika emosi teman sekelas",
            "Kaya ide orisinal, visual, dan ekspresif",
            "Antusias pada tugas proyek seni, bercerita, atau eksplorasi"
        ),
        manualIndicators = "Dahi tampak paling lebar (sering disertai garis rambut melengkung) lalu menyempit menuju dagu yang runcing.",
        teacherApproach = "Berikan ruang ekspresi kreatif seperti mind-map, presentasi visual, atau proyek terbuka dengan apresiasi personal."
    ),
    SEGITIGA(
        displayName = "Bentuk Segitiga",
        shortTitle = "Segitiga",
        summary = "Cenderung sangat fokus, analitis, serta memperhatikan detail kecil dalam tugas.",
        traits = listOf(
            "Teliti, sistematis, dan tekun mengamati detail",
            "Menyukai instruksi runtut dan alasan logis di balik materi",
            "Konsentrasi kuat saat mengerjakan tugas mandiri"
        ),
        manualIndicators = "Garis rahang atau bagian bawah wajah lebih lebar dan kokoh, sementara area dahi tampak lebih sempit atau meruncing.",
        teacherApproach = "Sediakan rubrik langkah demi langkah dan tugas analisis mendalam agar fokus serta ketelitiannya tersalurkan optimal."
    );

    companion object {
        fun fromLabel(raw: String): FaceShapeType {
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull {
                normalized.contains(it.shortTitle.lowercase())
            } ?: OVAL
        }
    }
}

data class FacialProportions(
    val eyes: String,
    val nose: String,
    val mouth: String,
    val forehead: String
)

data class EmotionReading(
    val primaryEmotion: String,
    val intensityLabel: String,
    val expressionCues: String,
    val learningMoodNote: String
)

data class PsychologicalDimension(
    val name: String,
    val score: Int,
    val levelLabel: String,
    val summary: String
)

data class FaceScanResult(
    val faceDetected: Boolean,
    val noFaceReason: String,
    val studentLabel: String,
    val observationContext: String,
    val faceShape: FaceShapeType,
    val faceShapeConfidenceNote: String,
    val proportions: FacialProportions,
    val emotion: EmotionReading,
    val dimensions: List<PsychologicalDimension>,
    val characterTendencies: List<String>,
    val teacherApproachTips: List<String>,
    val disclaimerNote: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiPlatformInfo(
    val name: String,
    val category: String,
    val description: String,
    val focusParameters: List<String>
)

data class ComparisonRow(
    val parameter: String,
    val aiPhysiognomy: String,
    val officialAssessment: String
)

data class EthicsCaseScenario(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object PhysiognomyCatalog {
    val observationContexts = listOf(
        "Umum di Kelas",
        "Hari Pertama Masuk",
        "Diskusi Kelompok",
        "Tugas Mandiri",
        "Saat Konseling Awal"
    )

    val platforms = listOf(
        AiPlatformInfo(
            name = "MeByFace",
            category = "Fisiognomi Geometri AI",
            description = "Platform berbasis AI yang menganalisis kecenderungan kepribadian dari struktur, proporsi, dan geometri wajah unik dengan memadukan teori Barat dan Timur.",
            focusParameters = listOf("Proporsi Dahi & Rahang", "Simetri Mata-Hidung", "Sintesis Teori Barat & Timur")
        ),
        AiPlatformInfo(
            name = "Face Reader & Traits Analyzer",
            category = "Computer Vision Psikologis",
            description = "Aplikasi mobile berbasis computer vision untuk memetakan indikator dimensi psikologis siswa dalam interaksi sehari-hari.",
            focusParameters = listOf("Aktivitas Mental", "Gaya Komunikasi", "Tingkat Kemandirian", "Kompetensi Sosial")
        ),
        AiPlatformInfo(
            name = "Affectiva & Noldus FaceReader",
            category = "Emotion AI Riset Pendidikan",
            description = "Perangkat lunak riset lanjutan yang merekam 6 ekspresi universal siswa secara mendalam untuk memantau kondisi psiko-emosional sesaat ketika belajar.",
            focusParameters = listOf("6 Ekspresi Universal", "Keterlibatan Emosi Sesaat", "Riset Kondisi Belajar")
        )
    )

    val universalEmotions = listOf(
        "Senang / Antusias",
        "Sedih / Murung",
        "Terkejut / Ingin Tahu",
        "Takut / Cemas",
        "Marah / Tegang",
        "Jijik / Tidak Nyaman"
    )

    val comparisonRows = listOf(
        ComparisonRow(
            parameter = "Fungsi Utama",
            aiPhysiognomy = "Membaca kecenderungan sifat berdasarkan geometri fisik dan ekspresi/kerutan wajah.",
            officialAssessment = "Mengukur gaya kognitif, kepribadian terstruktur, dan potensi akademik secara akurat."
        ),
        ComparisonRow(
            parameter = "Tingkat Validitas",
            aiPhysiognomy = "Cenderung bersifat prediksi awal, pengamatan luar, atau hiburan edukatif (just for fun).",
            officialAssessment = "Teruji secara ilmiah, valid, reliabel, dan diakui secara akademis maupun klinis."
        ),
        ComparisonRow(
            parameter = "Pemanfaatan di Sekolah",
            aiPhysiognomy = "Membantu guru mendekati siswa secara interpersonal dengan lebih cepat dan empatik.",
            officialAssessment = "Menentukan metode belajar (learning style), peminatan, dan arah karier masa depan siswa."
        ),
        ComparisonRow(
            parameter = "Sifat Pengukuran",
            aiPhysiognomy = "Menggabungkan ciri fisik luar dengan deteksi emosi sesaat saat pembelajaran berlangsung.",
            officialAssessment = "Mengukur konstruk psikologis jangka panjang melalui instrumen terstandar (DISC, MBTI, TPA, Minat Bakat)."
        )
    )

    val ethicsScenarios = listOf(
        EthicsCaseScenario(
            id = 1,
            question = "Hasil scan AI menunjukkan seorang siswa memiliki wajah bentuk Persegi (berjiwa pemimpin), namun hari ini ekspresinya tampak tegang dan murung. Tindakan guru yang paling tepat adalah...",
            options = listOf(
                "Langsung menunjuknya menjadi ketua kelas agar kembali percaya diri.",
                "Membedakan ciri bentuk wajah dengan kondisi emosi sesaat, lalu menyapanya secara personal dengan empatik.",
                "Mencatat kepribadiannya di rapor sebagai siswa yang mudah marah."
            ),
            correctIndex = 1,
            explanation = "Penting membedakan ekspresi/emosi sesaat (Emotion AI) dari karakter jangka panjang. Pendekatan interpersonal yang hangat jauh lebih tepat daripada melabeli siswa."
        ),
        EthicsCaseScenario(
            id = 2,
            question = "Sekolah ingin memetakan gaya belajar dan rekomendasi jurusan siswa kelas akhir untuk kebutuhan konseling resmi. Instrumen mana yang seharusnya dijadikan dasar?",
            options = listOf(
                "Analisis fisiognomi wajah manual karena lebih cepat diamati langsung.",
                "Asesmen psikologi terstandar seperti tes kepribadian DISC, MBTI, TPA, atau Tes Minat Bakat.",
                "Gabungan foto selfie siswa selama satu minggu tanpa tes tertulis."
            ),
            correctIndex = 1,
            explanation = "Sesuai catatan etis, pemindaian wajah hanya merupakan indikator awal. Keputusan akademik, rapor, atau konseling resmi wajib berlandaskan tes psikometri standar."
        ),
        EthicsCaseScenario(
            id = 3,
            question = "Pada pengamatan manual di kelas baru, seorang siswa memiliki wajah bentuk Segitiga dan terlihat memperhatikan detail instruksi tugas. Bagaimana guru dapat mendukungnya?",
            options = listOf(
                "Menyediakan panduan tugas terstruktur dan menghargai ketelitiannya sebagai pendekatan awal.",
                "Memaksanya selalu menjadi pembicara utama tanpa persiapan tertulis.",
                "Menganggap hasil fisiognomi sebagai vonis mutlak bahwa ia tidak bisa bekerja dalam tim."
            ),
            correctIndex = 0,
            explanation = "Fisiognomi digunakan secara positif sebagai titik awal komunikasi guru—bukan untuk membatasi atau melabeli potensi siswa."
        )
    )
}
