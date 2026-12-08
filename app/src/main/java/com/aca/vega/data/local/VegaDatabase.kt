package com.aca.vega.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        NoteEntity::class,
        FolderEntity::class,
        NoteLinkEntity::class,
        NoteVersionEntity::class,
        TemplateEntity::class,
        AiChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VegaDatabase : RoomDatabase() {

    abstract fun vegaDao(): VegaDao

    companion object {
        private const val DATABASE_NAME = "vega_notes.db"
        private const val PREF_SEED_FILE = "vega_db_seed_prefs"
        private const val KEY_INITIAL_SEED_DONE = "initial_seed_v1_done"

        @Volatile
        private var INSTANCE: VegaDatabase? = null

        private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getInstance(context: Context): VegaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VegaDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { db ->
                        INSTANCE = db
                        seedInitialDataIfNeeded(context.applicationContext, db)
                    }
                instance
            }
        }

        private fun seedInitialDataIfNeeded(context: Context, db: VegaDatabase) {
            seedScope.launch {
                val dao = db.vegaDao()
                ensureBuiltInTemplates(dao)

                val prefs = context.getSharedPreferences(PREF_SEED_FILE, Context.MODE_PRIVATE)
                val alreadySeeded = prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)
                if (!alreadySeeded && dao.getAllNotesSnapshot().isEmpty() && dao.getAllFoldersSnapshot().isEmpty()) {
                    seedStarterWorkspace(dao)
                    prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
                }
            }
        }

        suspend fun ensureBuiltInTemplates(dao: VegaDao) {
            val existingCount = dao.getTemplateCount()
            if (existingCount > 0) {
                val existingIds = dao.getAllTemplatesSnapshot().map { it.id }.toSet()
                val missing = defaultTemplates().filter { it.id !in existingIds }
                if (missing.isNotEmpty()) {
                    dao.insertTemplates(missing)
                }
                return
            }
            dao.insertTemplates(defaultTemplates())
        }

        private fun defaultTemplates(): List<TemplateEntity> = listOf(
            TemplateEntity(
                id = 1L,
                name = "Proje Planı",
                defaultTitlePattern = "Proje: {{tarih}}",
                contentMarkdown = """
                    # Proje Özeti
                    > Bu projenin temel amacı, kapsamı ve beklenen çıktısı.

                    ## Hedefler ve Kriterler
                    - [ ] Ana hedef 1: Kapsam ve gereksinimlerin netleştirilmesi
                    - [ ] Ana hedef 2: İlk prototip ve mimari doğrulama
                    - [ ] Ana hedef 3: Test, inceleme ve teslimat

                    ## Mimari ve Bağlantılı Notlar
                    - İlgili kavramlar: [[Vega Rehberi: 3D Not Uzayı]]
                    - Kaynaklar ve referanslar:

                    ## Zaman Çizelgesi & Adımlar
                    1. **Hazırlık Aşaması:** Araştırma ve taslaklar
                    2. **Uygulama Aşaması:** Çekirdek geliştirme
                    3. **Sonuçlandırma:** Gözden geçirme ve arşivleme

                    ## Riskler ve Notlar
                    ```
                    Kritik bağımlılıkları veya teknik notları buraya ekleyin.
                    ```
                """.trimIndent(),
                isBuiltIn = true
            ),
            TemplateEntity(
                id = 2L,
                name = "Ders / Çalışma Notu",
                defaultTitlePattern = "Çalışma Notu: {{tarih}}",
                contentMarkdown = """
                    # Konu Başlığı ve Bağlam
                    > Kaynak / Ders / Kitap: 

                    ## Temel Kavramlar
                    - **Kavram 1:** Açıklama ve temel ilkeler.
                    - **Kavram 2:** Pratik kullanım alanı ve örnekler.

                    ## Detaylı Notlar ve Örnekler
                    ```
                    Formül, kod parçası veya teknik diyagram notu
                    ```

                    ## Sorular ve Tekrar Listesi
                    - [ ] Bu konunun ana fikrini kendi cümlelerimle özetleyebiliyor muyum?
                    - [ ] İlgili diğer notlarla [[Vega'ya Hoş Geldiniz]] bağlantısı kuruldu mu?

                    ## Kısa Özet (Feynman Tekniği)
                    Konuyu 3 cümlede sade bir dille özetleyin.
                """.trimIndent(),
                isBuiltIn = true
            ),
            TemplateEntity(
                id = 3L,
                name = "Yapılacaklar",
                defaultTitlePattern = "Yapılacaklar — {{tarih}}",
                contentMarkdown = """
                    # Günün Odak Noktası
                    > Bugün tamamlandığında en çok değer üretecek tek iş nedir?

                    ## Öncelikli Görevler
                    - [ ] En önemli odak görevi
                    - [ ] İkincil tamamlayıcı görev
                    - [ ] Kısa kontrol / geri bildirim

                    ## Rutin ve Takip
                    - [ ] Gelen kutusundaki kısa notları düzenle
                    - [ ] Bağlantılı notları gözden geçir

                    ## Gün Sonu Kısa Not
                    Bugün öğrenilen veya yarına devreden kısa notlar:
                """.trimIndent(),
                isBuiltIn = true
            )
        )

        private suspend fun seedStarterWorkspace(dao: VegaDao) {
            val now = System.currentTimeMillis()

            val folderGuideId = 1L
            val folderProjectsId = 2L

            val folders = listOf(
                FolderEntity(
                    id = folderGuideId,
                    name = "Başlangıç & Rehber",
                    colorHex = "#5A6B5C",
                    sectorIndex = 0,
                    createdAt = now - 60_000L
                ),
                FolderEntity(
                    id = folderProjectsId,
                    name = "Projeler & Fikirler",
                    colorHex = "#8C6D46",
                    sectorIndex = 1,
                    createdAt = now - 50_000L
                )
            )
            dao.insertFolders(folders)

            val noteWelcomeId = 1L
            val noteSpaceGuideId = 2L
            val noteMarkdownGuideId = 3L
            val noteQuickIdeaId = 4L

            val starterNotes = listOf(
                NoteEntity(
                    id = noteWelcomeId,
                    title = "Vega'ya Hoş Geldiniz",
                    content = """
                        # Vega: Sakin ve Yerel-Öncelikli Bilgi Uzayı
                        > Vega, düşüncelerinizi hem editoryal bir sadelikle yazmanız hem de **3D Not Uzayı** içinde organik bağlantılarıyla görmeniz için tasarlandı.

                        ## Temel İlkeler
                        - **%100 Yerel-Öncelikli (Offline-First):** Tüm notlarınız, sürümleriniz ve ekleriniz cihazınızda saklanır. API anahtarı girmediğiniz sürece sıfır internet isteği yapılır.
                        - **İki Ana Mod:** Üst çubuktan tek dokunuşla **Normal Mod** ile **3D Uzay Modu** arasında geçiş yapabilirsiniz.
                        - **Çift Yönlü Bağlantılar:** Metin içinde [[Vega Rehberi: 3D Not Uzayı]] veya [[Markdown ve Bağlantı Sistemi]] şeklinde yazdığınız her bağlantı otomatik olarak ışık köprüsü kurar ve hedef notun altında **Geri Bağlantılar (Backlinks)** olarak görünür.

                        ## İlk Adımlar Kontrol Listesi
                        - [x] Vega'yı aç ve ilk gezegen notunu incele
                        - [ ] Üst çubuktan **3D Uzay** moduna geçip gezegen ve uyduları döndür
                        - [ ] Editörde **Odak** veya **Okuma** modunu dene
                        - [ ] Sağ alttaki hızlı yakalama (Quick Capture) ile 3 saniyede yeni bir not düş
                    """.trimIndent(),
                    folderId = folderGuideId,
                    tagsCsv = "rehber,vega,başlangıç",
                    posX = 260f,
                    posY = 0f,
                    posZ = 0f,
                    isPositionLocked = false,
                    isPinned = true,
                    isArchived = false,
                    isTrashed = false,
                    attachmentsJson = "[]",
                    createdAt = now - 40_000L,
                    updatedAt = now - 10_000L
                ),
                NoteEntity(
                    id = noteSpaceGuideId,
                    title = "Vega Rehberi: 3D Not Uzayı",
                    content = """
                        # 3D Not Uzayı ve Altın Spiral Yerleşimi
                        > Vega'da hiçbir yıldız veya gezegen rastgele konumlandırılmaz. Her klasör kendi takımyıldızı sektörüne sahiptir.

                        ## Gök Cismi Sınıflandırması
                        1. **Gezegen (İnce Halkalı Büyük):** Sabitlenmiş veya 4+ bağlantısı olan merkez notlar (ör. [[Vega'ya Hoş Geldiniz]]).
                        2. **Yıldız (Orta Boy):** Standart çalışma ve düşünce notları.
                        3. **Uydu (Küçük):** Kısa notlar veya bir ana nottan **Bağlı Not Ekle** / `[[Not Adı]]` ile doğan yörünge notları (ör. [[Kısa Fikir: Odaklanma Ritüeli]]).

                        ## Dokunmatik Kontroller
                        - **Tek Parmak Boşlukta Sürükleme:** Kamerayı yörüngede döndürür (Orbit).
                        - **İki Parmak (Pinch & Pan):** Yakınlaştırma ve kaydırma yapar.
                        - **Nota Dokunma ve Taşıma:** Seçili notu uzayda istediğiniz koordinata sürüklediğinizde konumu kilitlenir. Ayarlardan *Uzayı Standarda Göre Yeniden Diz* seçeneğiyle istediğiniz an Altın Spiral düzenine dönebilirsiniz.
                    """.trimIndent(),
                    folderId = folderGuideId,
                    tagsCsv = "uzay,3d,rehber",
                    posX = 312f,
                    posY = 24f,
                    posZ = 38f,
                    isPositionLocked = false,
                    isPinned = false,
                    isArchived = false,
                    isTrashed = false,
                    attachmentsJson = "[]",
                    createdAt = now - 30_000L,
                    updatedAt = now - 20_000L
                ),
                NoteEntity(
                    id = noteMarkdownGuideId,
                    title = "Markdown ve Bağlantı Sistemi",
                    content = """
                        # Editoryal Yazım ve Sürüm Güvenliği
                        > Zengin Markdown desteği, sesli dikte ve güvenli sürüm geçmişi.

                        ## Öne Çıkan Araçlar
                        - `[[` yazdığınız anda mevcut notlarınız için canlı otomatik tamamlama açılır: [[Vega'ya Hoş Geldiniz]].
                        - İki notu birleştirmeden (Merge) veya isteğe bağlı BYOK AI önerilerini uygulamadan önce Vega **zorunlu önizleme** sunar ve eski hali **Sürüm Geçmişi** tablosuna otomatik kaydeder.

                        ```kotlin
                        // Vega %100 yerel ve deterministik çalışır
                        val offlineFirst = true
                        ```
                    """.trimIndent(),
                    folderId = folderProjectsId,
                    tagsCsv = "markdown,editör,ipucu",
                    posX = -260f,
                    posY = 18f,
                    posZ = -24f,
                    isPositionLocked = false,
                    isPinned = false,
                    isArchived = false,
                    isTrashed = false,
                    attachmentsJson = "[]",
                    createdAt = now - 25_000L,
                    updatedAt = now - 15_000L
                ),
                NoteEntity(
                    id = noteQuickIdeaId,
                    title = "Kısa Fikir: Odaklanma Ritüeli",
                    content = "Sabah ilk 25 dakika bildirimleri kapatıp [[Vega'ya Hoş Geldiniz]] üzerinden günlük not oluştur.",
                    folderId = null,
                    tagsCsv = "fikir,gelen-kutusu",
                    posX = 42f,
                    posY = -14f,
                    posZ = 22f,
                    isPositionLocked = false,
                    isPinned = false,
                    isArchived = false,
                    isTrashed = false,
                    attachmentsJson = "[]",
                    createdAt = now - 12_000L,
                    updatedAt = now - 5_000L
                )
            )
            dao.insertNotes(starterNotes)

            val starterLinks = listOf(
                NoteLinkEntity(
                    sourceNoteId = noteWelcomeId,
                    targetNoteId = noteSpaceGuideId,
                    createdAt = now - 9_000L
                ),
                NoteLinkEntity(
                    sourceNoteId = noteWelcomeId,
                    targetNoteId = noteMarkdownGuideId,
                    createdAt = now - 8_000L
                ),
                NoteLinkEntity(
                    sourceNoteId = noteSpaceGuideId,
                    targetNoteId = noteQuickIdeaId,
                    createdAt = now - 7_000L
                ),
                NoteLinkEntity(
                    sourceNoteId = noteQuickIdeaId,
                    targetNoteId = noteWelcomeId,
                    createdAt = now - 6_000L
                )
            )
            dao.insertNoteLinks(starterLinks)
        }
    }
}
