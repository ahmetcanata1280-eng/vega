package com.aca.vega.domain.space3d

import com.aca.vega.data.local.FolderEntity
import com.aca.vega.data.local.NoteEntity
import com.aca.vega.data.local.NoteLinkEntity
import com.aca.vega.domain.model.CelestialBodyType
import com.aca.vega.domain.model.SpaceEdgeRenderModel
import com.aca.vega.domain.model.SpaceNodeRenderModel
import com.aca.vega.domain.model.SpaceSectorLabelModel
import com.aca.vega.domain.model.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * %100 Deterministik 3D Yerlesim Motoru (Sifir Random!).
 *
 * Kurallar:
 * 1) Klasorsuz notlar merkezdeki Gelen Kutusu kumesine (yaricap 0..180) yerlestirilir.
 * 2) Her klasor sabit sectorIndex acisal sektorune (altin/esit acisal bolum, merkez uzaklik 260+) yerlestirilir.
 * 3) Yeni notlar sektor icinde Altin Spiral (Fibonacci: altin aci 2.399963 rad, sqrt(index) yaricap
 *    ve deterministik z-katmani) ile cakismasiz konumlandirilir.
 * 4) [[Not Adi]] veya Bagli Not Ekle ile olusan notlar ana notun uydu yorungesine
 *    (orbit yaricapi ~68 birim, uydu sirasina gore esit/altin aci) dizilir.
 * 5) Siniflandirma:
 *    - isPinned || totalLinkCount >= 4 -> PLANET (ince halkali buyuk)
 *    - content.length < 120 && totalLinkCount <= 1 -> SATELLITE (kucuk)
 *    - digerleri -> STAR (orta boy)
 * 6) Sürüklenen notlarin (isPositionLocked = true) koordinati korunur; yalnizca
 *    "Uzayi Standarda Gore Yeniden Diz" (forceResetAll = true) secildiginde tum kilitler kalkar.
 */
class SpaceLayoutEngine {

    companion object {
        // Altin aci: pi * (3 - sqrt(5)) ≈ 2.399963229728653 radyan (~137.507764 derece)
        const val GOLDEN_ANGLE_RAD: Float = 2.3999632f
        const val TWO_PI: Float = (2.0 * PI).toFloat()

        // Gelen Kutusu (klasorsuz notlar) merkez kume sabitleri (0..180 birim yaricap)
        const val INBOX_BASE_RADIUS: Float = 34f
        const val INBOX_STEP_RADIUS: Float = 38f
        const val INBOX_MAX_RADIUS: Float = 180f

        // Klasor sektor merkez sabitleri (260+ birim uzaklik)
        const val SECTOR_BASE_DISTANCE: Float = 290f
        const val SECTOR_RING_DISTANCE_STEP: Float = 135f
        const val SECTOR_LOCAL_STEP_RADIUS: Float = 44f
        const val SECTOR_LOCAL_MAX_RADIUS: Float = 210f

        // Bagli not / [[WikiLink]] uydu yorungesi sabitleri
        const val SATELLITE_ORBIT_RADIUS: Float = 68f
        const val SATELLITE_ORBIT_Z_AMPLITUDE: Float = 22f

        // Z-ekseni deterministik katmanlama genligi
        const val Z_LAYER_STEP: Float = 28f
        const val Z_WAVE_AMPLITUDE: Float = 42f

        // Minimum cakismasiz dugum mesafesi
        const val MIN_NODE_SEPARATION: Float = 42f
    }

    /**
     * Bir notun Gezegen, Yildiz veya Uydu sinifini kesin kurallara gore belirler.
     */
    fun classifyCelestialBody(
        isPinned: Boolean,
        contentLength: Int,
        totalLinkCount: Int
    ): CelestialBodyType {
        return when {
            isPinned || totalLinkCount >= 4 -> CelestialBodyType.PLANET
            contentLength < 120 && totalLinkCount <= 1 -> CelestialBodyType.SATELLITE
            else -> CelestialBodyType.STAR
        }
    }

    fun baseRadiusForBodyType(bodyType: CelestialBodyType): Float {
        return when (bodyType) {
            CelestialBodyType.PLANET -> 24f
            CelestialBodyType.STAR -> 14.5f
            CelestialBodyType.SATELLITE -> 9.2f
        }
    }

    /**
     * Belirli bir klasorun (veya null ise Gelen Kutusu'nun) 3D uzaydaki sektor merkezini hesaplar.
     * Klasorsuz Gelen Kutusu her zaman (0, 0, 0) merkezindedir.
     * Klasorler sectorIndex degerine gore deterministik acisal sektörlere (uzaklik >= 260) yerlesir.
     */
    fun computeSectorCenter(
        folder: FolderEntity?,
        totalFoldersCount: Int
    ): Vec3 {
        if (folder == null) {
            return Vec3.ZERO
        }
        val safeIdx = max(0, folder.sectorIndex)
        val count = max(1, totalFoldersCount)

        // Sektör açısı: klasör sayısı 12'ye kadar eşit açısal dilim + hafif altın faz,
        // daha fazla klasör varsa doğrudan altın açı dağılımı.
        val angleRad: Float = if (count <= 12) {
            (safeIdx.toFloat() / count.toFloat()) * TWO_PI + (safeIdx % 2) * 0.18f
        } else {
            safeIdx * GOLDEN_ANGLE_RAD
        }

        // Halka mesafesi: her zaman 260+ (ilk halka 290, sonraki halkalar 425...)
        val ringIndex = safeIdx / 8
        val radialDistance = SECTOR_BASE_DISTANCE + (ringIndex * SECTOR_RING_DISTANCE_STEP) +
            ((safeIdx % 3) * 24f)

        // Deterministik Z katmanı (sektörler arası derinlik farkı)
        val sectorZ = sin(safeIdx * GOLDEN_ANGLE_RAD) * 54f + ((safeIdx % 3) - 1) * 26f

        val cx = cos(angleRad) * radialDistance
        val cy = sin(angleRad) * radialDistance
        return Vec3(cx, cy, sectorZ)
    }

    /**
     * Sektör içinde (Gelen Kutusu veya Klasör) verilen sıra indeksine göre
     * Altın Spiral (Fibonacci) formülüyle deterministik 3D koordinat üretir.
     */
    fun computeFibonacciSectorPosition(
        sectorCenter: Vec3,
        indexInSector: Int,
        isInbox: Boolean,
        sectorPhaseOffset: Float = 0f
    ): Vec3 {
        val safeIndex = max(0, indexInSector)

        if (isInbox) {
            // Merkezdeki Gelen Kutusu kümesi (yarıçap 0..180 arası)
            if (safeIndex == 0) {
                return Vec3(0f, 0f, 0f)
            }
            val rawRadius = INBOX_BASE_RADIUS + sqrt(safeIndex.toFloat()) * INBOX_STEP_RADIUS
            val clampedRadius = min(INBOX_MAX_RADIUS, rawRadius)
            val theta = safeIndex * GOLDEN_ANGLE_RAD
            val zLayer = ((safeIndex % 5) - 2) * (Z_LAYER_STEP * 0.75f) +
                cos(theta * 0.5f) * 18f

            return Vec3(
                x = sectorCenter.x + cos(theta) * clampedRadius,
                y = sectorCenter.y + sin(theta) * clampedRadius,
                z = sectorCenter.z + zLayer
            )
        } else {
            // Klasör sektörü içi Altın Spiral yerleşim
            val localRadius = if (safeIndex == 0) {
                0f
            } else {
                min(
                    SECTOR_LOCAL_MAX_RADIUS,
                    28f + sqrt(safeIndex.toFloat()) * SECTOR_LOCAL_STEP_RADIUS
                )
            }
            val theta = (safeIndex * GOLDEN_ANGLE_RAD) + sectorPhaseOffset
            val zOffset = ((safeIndex % 5) - 2) * Z_LAYER_STEP +
                sin(theta * 0.7f) * (Z_WAVE_AMPLITUDE * 0.5f)

            return Vec3(
                x = sectorCenter.x + cos(theta) * localRadius,
                y = sectorCenter.y + sin(theta) * localRadius,
                z = sectorCenter.z + zOffset
            )
        }
    }

    /**
     * [[Not Adı]] veya "Bağlı Not Ekle" ile bir ana nottan (parent) doğan uydu notun
     * ana not etrafındaki deterministik yörünge (orbit yarıçapı ~68 birim) koordinatını hesaplar.
     */
    fun computeSatelliteOrbitPosition(
        parentPosition: Vec3,
        satelliteOrdinal: Int,
        totalSatellitesOfParent: Int = max(1, satelliteOrdinal + 1),
        existingPositions: List<Vec3> = emptyList()
    ): Vec3 {
        val safeOrdinal = max(0, satelliteOrdinal)
        val count = max(1, totalSatellitesOfParent)

        // 1..6 arası uyduda eşit açısal dağılım + altın faz; daha fazlasında Altın Spiral yörünge
        val baseAngle = if (count <= 6) {
            (safeOrdinal.toFloat() / count.toFloat()) * TWO_PI + (GOLDEN_ANGLE_RAD * 0.25f)
        } else {
            safeOrdinal * GOLDEN_ANGLE_RAD
        }

        val orbitRing = safeOrdinal / 6
        val orbitRadius = SATELLITE_ORBIT_RADIUS + (orbitRing * 26f)
        val orbitInclinationZ = sin(baseAngle * 2f + safeOrdinal) * SATELLITE_ORBIT_Z_AMPLITUDE +
            ((safeOrdinal % 3) - 1) * 12f

        val candidate = Vec3(
            x = parentPosition.x + cos(baseAngle) * orbitRadius,
            y = parentPosition.y + sin(baseAngle) * orbitRadius,
            z = parentPosition.z + orbitInclinationZ
        )

        return resolveCollisionDeterministically(candidate, existingPositions)
    }

    /**
     * Yeni oluşturulan bir not için (isteğe bağlı olarak parentNote etrafında uydu veya
     * klasör/gelen kutusu sektöründe Altın Spiral ile) çakışmasız başlangıç (x, y, z) koordinatını hesaplar.
     */
    fun computeInitialPositionForNewNote(
        folder: FolderEntity?,
        allFolders: List<FolderEntity>,
        existingNotesInSameSector: List<NoteEntity>,
        allActiveNotes: List<NoteEntity>,
        parentNote: NoteEntity? = null,
        existingSatelliteCountOfParent: Int = 0
    ): Vec3 {
        val occupiedPositions = allActiveNotes
            .filter { !it.isArchived && !it.isTrashed }
            .map { Vec3(it.posX, it.posY, it.posZ) }

        if (parentNote != null) {
            val parentPos = Vec3(parentNote.posX, parentNote.posY, parentNote.posZ)
            return computeSatelliteOrbitPosition(
                parentPosition = parentPos,
                satelliteOrdinal = existingSatelliteCountOfParent,
                totalSatellitesOfParent = existingSatelliteCountOfParent + 1,
                existingPositions = occupiedPositions
            )
        }

        val totalFoldersCount = max(1, allFolders.size)
        val sectorCenter = computeSectorCenter(folder, totalFoldersCount)
        val isInbox = (folder == null)
        val indexInSector = existingNotesInSameSector.size
        val phaseOffset = (folder?.sectorIndex ?: 0) * 0.618034f

        val rawPos = computeFibonacciSectorPosition(
            sectorCenter = sectorCenter,
            indexInSector = indexInSector,
            isInbox = isInbox,
            sectorPhaseOffset = phaseOffset
        )

        return resolveCollisionDeterministically(rawPos, occupiedPositions)
    }

    /**
     * Tüm aktif uzayı standart kurallara göre yeniden hesaplar.
     *
     * @param notes Veritabanındaki notlar
     * @param folders Veritabanındaki klasörler
     * @param links Veritabanındaki not bağlantıları
     * @param forceResetAll true ise ("Uzayı Standarda Göre Yeniden Diz") isPositionLocked=true olanlar dahil
     *                      tüm notların kilitlerini kaldırır ve koordinatlarını baştan hesaplar.
     *                      false ise kilitli (kullanıcının sürüklediği) notların konumuna dokunmaz.
     * @return Koordinatları güncellenmiş NoteEntity listesi.
     */
    fun recalculateStandardLayout(
        notes: List<NoteEntity>,
        folders: List<FolderEntity>,
        links: List<NoteLinkEntity>,
        forceResetAll: Boolean = true
    ): List<NoteEntity> {
        if (notes.isEmpty()) return emptyList()

        val sortedFolders = folders.sortedWith(
            compareBy<FolderEntity> { it.sectorIndex }.thenBy { it.id }
        )
        val folderById = sortedFolders.associateBy { it.id }
        val totalFoldersCount = max(1, sortedFolders.size)

        // Bağlantı haritaları (toplam bağlantı sayısı ve ebeveyn->uydu tespiti için)
        val outgoingMap = mutableMapOf<Long, MutableList<Long>>()
        val incomingMap = mutableMapOf<Long, MutableList<Long>>()
        val degreeMap = mutableMapOf<Long, Int>()

        for (link in links) {
            if (link.sourceNoteId == link.targetNoteId) continue
            outgoingMap.getOrPut(link.sourceNoteId) { mutableListOf() }.add(link.targetNoteId)
            incomingMap.getOrPut(link.targetNoteId) { mutableListOf() }.add(link.sourceNoteId)
        }

        for (note in notes) {
            val outSet = outgoingMap[note.id]?.toSet() ?: emptySet()
            val inSet = incomingMap[note.id]?.toSet() ?: emptySet()
            degreeMap[note.id] = (outSet + inSet).size
        }

        val placedPositions = mutableMapOf<Long, Vec3>()
        val lockedStateMap = mutableMapOf<Long, Boolean>()

        // 1. Adım: forceResetAll == false ise kilitli notların mevcut konumlarını koru
        if (!forceResetAll) {
            for (note in notes) {
                if (note.isPositionLocked && (note.posX != 0f || note.posY != 0f || note.posZ != 0f)) {
                    placedPositions[note.id] = Vec3(note.posX, note.posY, note.posZ)
                    lockedStateMap[note.id] = true
                }
            }
        }

        // Uydu adaylarını tespit et:
        // Tek bir ana nota bağlı (incoming == 1, outgoing == 0 veya toplam bağlantı == 1) ve
        // sabitlenmemiş, kısa/uydu niteliğindeki veya aynı klasördeki bağlı alt notlar.
        val satelliteToParentMap = mutableMapOf<Long, Long>()
        val noteById = notes.associateBy { it.id }

        for (note in notes) {
            if (placedPositions.containsKey(note.id)) continue
            val totalDeg = degreeMap[note.id] ?: 0
            if (!note.isPinned && totalDeg == 1) {
                val parentCandidateId = incomingMap[note.id]?.firstOrNull()
                    ?: outgoingMap[note.id]?.firstOrNull()
                val parentNote = parentCandidateId?.let { noteById[it] }
                if (parentNote != null && parentNote.id != note.id) {
                    val parentDeg = degreeMap[parentNote.id] ?: 0
                    val sameFolder = parentNote.folderId == note.folderId
                    // Ana notun bağlantı sayısı daha fazlaysa, sabitliyse veya daha önce oluşturulmuşsa
                    val isParentPrimary = parentNote.isPinned ||
                        parentDeg > totalDeg ||
                        (parentDeg == totalDeg && parentNote.id < note.id)

                    if (sameFolder && isParentPrimary) {
                        satelliteToParentMap[note.id] = parentNote.id
                    }
                }
            }
        }

        // Bir ebeveyn kendisi de başka bir notun uydusu olarak işaretlendiyse zinciri kır (1 seviye uydu yörüngesi)
        val flattenedSatellites = satelliteToParentMap.filterValues { parentId ->
            !satelliteToParentMap.containsKey(parentId)
        }

        // 2. Adım: Ana (uydu olmayan) notları sektörlerine göre grupla ve Altın Spiral ile yerleştir
        val primaryNotes = notes.filter { !flattenedSatellites.containsKey(it.id) }
        val groupedByFolder: Map<Long?, List<NoteEntity>> = primaryNotes.groupBy { note ->
            note.folderId?.takeIf { folderById.containsKey(it) }
        }

        for ((folderId, sectorNotes) in groupedByFolder) {
            val folder = folderId?.let { folderById[it] }
            val sectorCenter = computeSectorCenter(folder, totalFoldersCount)
            val isInbox = (folder == null)
            val phaseOffset = (folder?.sectorIndex ?: 0) * 0.618034f

            // Sektör merkezine önce Gezegenler (sabitli / çok bağlantılı), sonra Yıldızlar, en son küçük notlar
            // deterministik olarak (isPinned DESC, bağlantı sayısı DESC, createdAt ASC, id ASC) dizilir.
            val orderedSectorNotes = sectorNotes.sortedWith(
                compareByDescending<NoteEntity> { it.isPinned }
                    .thenByDescending { degreeMap[it.id] ?: 0 }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )

            orderedSectorNotes.forEachIndexed { indexInSector, note ->
                if (!placedPositions.containsKey(note.id)) {
                    val rawPos = computeFibonacciSectorPosition(
                        sectorCenter = sectorCenter,
                        indexInSector = indexInSector,
                        isInbox = isInbox,
                        sectorPhaseOffset = phaseOffset
                    )
                    val resolvedPos = resolveCollisionDeterministically(
                        candidate = rawPos,
                        existingPositions = placedPositions.values.toList()
                    )
                    placedPositions[note.id] = resolvedPos
                    lockedStateMap[note.id] = false
                }
            }
        }

        // 3. Adım: Uydu notları ana notlarının ~68 birim yörüngesine yerleştir
        val satellitesByParent: Map<Long, List<NoteEntity>> = flattenedSatellites.entries
            .mapNotNull { (satId, parentId) ->
                val satNote = noteById[satId] ?: return@mapNotNull null
                parentId to satNote
            }
            .groupBy({ it.first }, { it.second })

        for ((parentId, satNotes) in satellitesByParent) {
            val parentPos = placedPositions[parentId] ?: Vec3.ZERO
            val orderedSats = satNotes.sortedWith(
                compareBy<NoteEntity> { it.createdAt }.thenBy { it.id }
            )
            val totalSats = orderedSats.size
            orderedSats.forEachIndexed { ordinal, satNote ->
                if (!placedPositions.containsKey(satNote.id)) {
                    val orbitPos = computeSatelliteOrbitPosition(
                        parentPosition = parentPos,
                        satelliteOrdinal = ordinal,
                        totalSatellitesOfParent = totalSats,
                        existingPositions = placedPositions.values.toList()
                    )
                    placedPositions[satNote.id] = orbitPos
                    lockedStateMap[satNote.id] = false
                }
            }
        }

        // 4. Adım: Güncellenmiş NoteEntity listesini döndür
        return notes.map { note ->
            val finalPos = placedPositions[note.id] ?: Vec3(note.posX, note.posY, note.posZ)
            val finalLocked = if (forceResetAll) false else (lockedStateMap[note.id] ?: note.isPositionLocked)
            note.copy(
                posX = finalPos.x,
                posY = finalPos.y,
                posZ = finalPos.z,
                isPositionLocked = finalLocked
            )
        }
    }

    /**
     * 3D Not Uzayı Canvas'ı için aktif notları, bağlantı köprülerini ve sektör merkez etiketlerini üretir.
     * Arşivlenen (isArchived) ve Çöp Kutusundaki (isTrashed) notlar 3D uzaydan kesinlikle gizlenir.
     */
    fun buildSpaceSceneModels(
        notes: List<NoteEntity>,
        folders: List<FolderEntity>,
        links: List<NoteLinkEntity>,
        selectedFolderIdFilter: Long? = null,
        selectedTagFilter: String? = null
    ): Triple<List<SpaceNodeRenderModel>, List<SpaceEdgeRenderModel>, List<SpaceSectorLabelModel>> {
        val sortedFolders = folders.sortedWith(
            compareBy<FolderEntity> { it.sectorIndex }.thenBy { it.id }
        )
        val folderById = sortedFolders.associateBy { it.id }
        val totalFoldersCount = max(1, sortedFolders.size)

        // Yalnızca aktif (arşivlenmemiş ve çöpe atılmamış) notlar 3D uzayda yer alır
        val visibleNotes = notes.filter { note ->
            !note.isArchived &&
                !note.isTrashed &&
                (selectedFolderIdFilter == null || note.folderId == selectedFolderIdFilter) &&
                (selectedTagFilter.isNullOrBlank() || noteHasTag(note.tagsCsv, selectedTagFilter))
        }

        val visibleNoteIds = visibleNotes.map { it.id }.toHashSet()

        // Bağlantı sayılarını hesapla
        val outgoingCountMap = mutableMapOf<Long, Int>()
        val incomingCountMap = mutableMapOf<Long, Int>()
        val uniqueNeighborMap = mutableMapOf<Long, MutableSet<Long>>()

        for (link in links) {
            if (link.sourceNoteId == link.targetNoteId) continue
            outgoingCountMap[link.sourceNoteId] = (outgoingCountMap[link.sourceNoteId] ?: 0) + 1
            incomingCountMap[link.targetNoteId] = (incomingCountMap[link.targetNoteId] ?: 0) + 1
            uniqueNeighborMap.getOrPut(link.sourceNoteId) { mutableSetOf() }.add(link.targetNoteId)
            uniqueNeighborMap.getOrPut(link.targetNoteId) { mutableSetOf() }.add(link.sourceNoteId)
        }

        // Eğer bir notun koordinatı (0,0,0) ise ve birden fazla not (0,0,0)'da çakışıyorsa,
        // çizim sırasında deterministik konumlarını garanti altına al
        val needsFallbackPlacement = visibleNotes.count {
            it.posX == 0f && it.posY == 0f && it.posZ == 0f
        } > 1

        val effectiveNotes = if (needsFallbackPlacement) {
            recalculateStandardLayout(
                notes = visibleNotes,
                folders = sortedFolders,
                links = links,
                forceResetAll = false
            )
        } else {
            visibleNotes
        }

        val nodeModels = effectiveNotes.map { note ->
            val folder = note.folderId?.let { folderById[it] }
            val outCount = outgoingCountMap[note.id] ?: 0
            val inCount = incomingCountMap[note.id] ?: 0
            val totalUniqueLinks = uniqueNeighborMap[note.id]?.size ?: (outCount + inCount)

            val bodyType = classifyCelestialBody(
                isPinned = note.isPinned,
                contentLength = note.content.trim().length,
                totalLinkCount = totalUniqueLinks
            )

            val parsedTags = note.tagsCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            SpaceNodeRenderModel(
                noteId = note.id,
                title = note.title.ifBlank { "Başlıksız Not" },
                snippet = buildCleanSnippet(note.content),
                folderId = folder?.id,
                folderName = folder?.name ?: "Gelen Kutusu",
                folderColorHex = folder?.colorHex ?: "#7C857B",
                tags = parsedTags,
                position = Vec3(note.posX, note.posY, note.posZ),
                bodyType = bodyType,
                totalLinkCount = totalUniqueLinks,
                isPinned = note.isPinned,
                isPositionLocked = note.isPositionLocked,
                baseRadiusDp = baseRadiusForBodyType(bodyType)
            )
        }

        val nodePosById = nodeModels.associate { it.noteId to it.position }

        // Çift yönlü tekrarları tek ışık köprüsü çizgisinde birleştir
        val seenEdgePairs = mutableSetOf<Pair<Long, Long>>()
        val edgeModels = mutableListOf<SpaceEdgeRenderModel>()

        for (link in links) {
            val a = link.sourceNoteId
            val b = link.targetNoteId
            if (a == b || !visibleNoteIds.contains(a) || !visibleNoteIds.contains(b)) continue

            val canonicalPair = if (a < b) (a to b) else (b to a)
            if (seenEdgePairs.add(canonicalPair)) {
                val startPos = nodePosById[a] ?: continue
                val endPos = nodePosById[b] ?: continue
                edgeModels.add(
                    SpaceEdgeRenderModel(
                        sourceNoteId = a,
                        targetNoteId = b,
                        sourcePos = startPos,
                        targetPos = endPos
                    )
                )
            }
        }

        // Sektör merkez modellerini oluştur (Gelen Kutusu + Klasörler)
        val sectorCenters = mutableListOf<SpaceSectorLabelModel>()
        val inboxCount = nodeModels.count { it.folderId == null }
        if (inboxCount > 0 || selectedFolderIdFilter == null) {
            sectorCenters.add(
                SpaceSectorLabelModel(
                    folderId = null,
                    name = "Gelen Kutusu",
                    colorHex = "#7C857B",
                    centerPos = Vec3.ZERO,
                    noteCount = inboxCount
                )
            )
        }

        for (folder in sortedFolders) {
            if (selectedFolderIdFilter != null && selectedFolderIdFilter != folder.id) continue
            val centerPos = computeSectorCenter(folder, totalFoldersCount)
            val countInFolder = nodeModels.count { it.folderId == folder.id }
            sectorCenters.add(
                SpaceSectorLabelModel(
                    folderId = folder.id,
                    name = folder.name,
                    colorHex = folder.colorHex,
                    centerPos = centerPos,
                    noteCount = countInFolder
                )
            )
        }

        return Triple(nodeModels, edgeModels, sectorCenters)
    }

    /**
     * İki düğüm birbirine MIN_NODE_SEPARATION'dan daha yakınsa,
     * Altın Spiral adımlarıyla %100 deterministik olarak çakışmayı çözer.
     */
    private fun resolveCollisionDeterministically(
        candidate: Vec3,
        existingPositions: List<Vec3>
    ): Vec3 {
        if (existingPositions.isEmpty()) return candidate

        var current = candidate
        var step = 1
        while (step <= 24 && hasCollision(current, existingPositions)) {
            val angle = step * GOLDEN_ANGLE_RAD
            val nudgeRadius = 18f + (step * 8f)
            val nudgeZ = ((step % 3) - 1) * 14f
            current = Vec3(
                x = candidate.x + cos(angle) * nudgeRadius,
                y = candidate.y + sin(angle) * nudgeRadius,
                z = candidate.z + nudgeZ
            )
            step++
        }
        return current
    }

    private fun hasCollision(pos: Vec3, others: List<Vec3>): Boolean {
        for (other in others) {
            if (pos.distanceTo(other) < MIN_NODE_SEPARATION) {
                return true
            }
        }
        return false
    }

    private fun noteHasTag(tagsCsv: String, targetTag: String): Boolean {
        val cleanTarget = targetTag.trim().removePrefix("#").lowercase()
        if (cleanTarget.isEmpty()) return true
        return tagsCsv
            .split(",")
            .any { it.trim().removePrefix("#").lowercase() == cleanTarget }
    }

    private fun buildCleanSnippet(markdown: String): String {
        val singleLine = markdown
            .lineSequence()
            .map { line ->
                line.trim()
                    .removePrefix("#")
                    .removePrefix("#")
                    .removePrefix("#")
                    .removePrefix("- [ ]")
                    .removePrefix("- [x]")
                    .removePrefix("- [X]")
                    .removePrefix(">")
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return if (singleLine.length <= 110) singleLine else singleLine.take(107) + "..."
    }
}
