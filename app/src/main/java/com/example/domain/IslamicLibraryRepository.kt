package com.example.domain

import android.content.Context
import android.util.LruCache
import com.example.data.QuranSeedData
import com.example.data.remote.IslamicNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

class IslamicLibraryRepository(private val context: Context) {

    private data class ParsedHadithJsonBook(
        val chapters: List<BookChapter>,
        val entriesByChapter: Map<Int, List<BookTextEntry>>
    )

    private val client = IslamicNetworkClient.sharedOkHttp
    private val parsedHadithBookCache = LruCache<String, ParsedHadithJsonBook>(2)

    private val rootDir: File by lazy {
        File(context.filesDir, "islamic_library").apply { mkdirs() }
    }

    private fun writeTextAtomically(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun tafsirFile(slug: String, surahNumber: Int): File {
        val dir = File(rootDir, "tafsir/$slug").apply { mkdirs() }
        return File(dir, "$surahNumber.json")
    }

    private fun hadithInfoFile(): File = File(rootDir, "hadith_info.json")

    private fun hadithSectionFile(bookKey: String, sectionId: String): File {
        val dir = File(rootDir, "hadith_sections/$bookKey").apply { mkdirs() }
        val safe = sectionId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$safe.json")
    }

    private fun hadithJsonFile(bookId: String): File {
        val dir = File(rootDir, "hadith_json").apply { mkdirs() }
        return File(dir, "$bookId.json")
    }

    private fun wikisourceChapterFile(bookId: String, chapterId: String): File {
        val dir = File(rootDir, "wikisource/$bookId").apply { mkdirs() }
        val safe = chapterId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$safe.json")
    }

    private fun archiveMetaFile(archiveId: String): File {
        val dir = File(rootDir, "archive_meta").apply { mkdirs() }
        val safe = archiveId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir, "$safe.json")
    }

    private fun pdfBookDir(bookId: String): File = File(rootDir, "pdfs/$bookId").apply { mkdirs() }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_")

    fun isWikisourceChapterCached(bookId: String, chapterId: String): Boolean {
        val f = wikisourceChapterFile(bookId, chapterId)
        return f.exists() && f.length() > 80L
    }

    fun getDownloadedBookIds(books: List<IslamicBook>): Set<String> {
        val result = mutableSetOf<String>()
        for (book in books) {
            val cached = when (book.sourceType) {
                LibrarySourceType.TAFSIR_API -> {
                    val dir = File(rootDir, "tafsir/${book.sourceKey}")
                    dir.exists() && (dir.listFiles()?.isNotEmpty() == true)
                }
                LibrarySourceType.HADITH_SECTION_API -> {
                    val dir = File(rootDir, "hadith_sections/${book.sourceKey}")
                    dir.exists() && (dir.listFiles()?.isNotEmpty() == true)
                }
                LibrarySourceType.HADITH_JSON_API -> {
                    val f = File(rootDir, "hadith_json/${book.id}.json")
                    f.exists() && f.length() > 100L
                }
                LibrarySourceType.WIKISOURCE_BOOK -> {
                    val wsDir = File(rootDir, "wikisource/${book.id}")
                    val wsCached = wsDir.exists() && (wsDir.listFiles()?.any { it.length() > 80L } == true)
                    val pdfDir = File(rootDir, "pdfs/${book.id}")
                    val pdfCached = pdfDir.exists() && (pdfDir.listFiles()?.any { it.extension.equals("pdf", true) && it.length() > 1024L } == true)
                    wsCached || pdfCached
                }
                LibrarySourceType.ARCHIVE_PDF -> {
                    val dir = File(rootDir, "pdfs/${book.id}")
                    dir.exists() && (dir.listFiles()?.any { it.extension.equals("pdf", true) && it.length() > 1024L } == true)
                }
            }
            if (cached) result.add(book.id)
        }
        return result
    }

    suspend fun getBookChapters(book: IslamicBook): Result<List<BookChapter>> = withContext(Dispatchers.IO) {
        runCatching {
            when (book.sourceType) {
                LibrarySourceType.TAFSIR_API -> {
                    QuranSeedData.allSurahsMetadata.map { surah ->
                        BookChapter(
                            id = surah.id.toString(),
                            number = surah.id,
                            titleAr = "سورة ${surah.name}",
                            subtitle = "${surah.totalAyahs} آية • ${surah.type}"
                        )
                    }
                }
                LibrarySourceType.HADITH_SECTION_API -> loadHadithApiSections(book.sourceKey)
                LibrarySourceType.HADITH_JSON_API -> loadHadithJsonChapters(book)
                LibrarySourceType.WIKISOURCE_BOOK -> loadWikisourceChapters(book)
                LibrarySourceType.ARCHIVE_PDF -> emptyList()
            }
        }
    }

    suspend fun loadChapterEntries(
        book: IslamicBook,
        chapter: BookChapter,
        forceRefresh: Boolean = false
    ): Result<List<BookTextEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (book.sourceType) {
                    LibrarySourceType.TAFSIR_API -> loadTafsirSurah(book.sourceKey, chapter.number)
                    LibrarySourceType.HADITH_SECTION_API -> loadHadithApiSectionEntries(book.sourceKey, chapter.id)
                    LibrarySourceType.HADITH_JSON_API -> loadHadithJsonChapterEntries(book, chapter.number)
                    LibrarySourceType.WIKISOURCE_BOOK -> loadWikisourceChapterEntries(book, chapter, forceRefresh)
                    LibrarySourceType.ARCHIVE_PDF -> emptyList()
                }
            }
        }

    suspend fun fetchArchiveVolumes(book: IslamicBook, forceRefresh: Boolean = false): Result<List<ArchiveVolume>> {
        val archiveId = book.alternateArchiveKey ?: book.sourceKey
        return fetchArchiveVolumesForKey(book.id, archiveId, forceRefresh)
    }

    suspend fun fetchArchiveVolumesForKey(
        bookId: String,
        archiveId: String,
        forceRefresh: Boolean = false
    ): Result<List<ArchiveVolume>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val metaFile = archiveMetaFile(archiveId)
                val cachedRoot = if (!forceRefresh && metaFile.exists() && metaFile.length() > 50L) {
                    runCatching { JSONObject(metaFile.readText()) }
                        .onFailure { metaFile.delete() }
                        .getOrNull()
                } else null

                val root = cachedRoot ?: run {
                    val url = "https://archive.org/metadata/$archiveId"
                    val downloaded = fetchStringWithFallbacks(listOf(url))
                    val parsed = JSONObject(downloaded)
                    if (parsed.has("files")) {
                        writeTextAtomically(metaFile, downloaded)
                    }
                    parsed
                }
                val files = root.optJSONArray("files") ?: JSONArray()
                val rawPdfNames = mutableListOf<Pair<String, Long>>()

                for (i in 0 until files.length()) {
                    val item = files.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    if (name.endsWith(".pdf", ignoreCase = true)) {
                        val size = item.optString("size", "0").toLongOrNull() ?: 0L
                        rawPdfNames.add(name to size)
                    }
                }

                // Prefer non-_text PDFs when standard PDFs exist alongside OCR _text.pdf
                val nonTextPdfs = rawPdfNames.filterNot { it.first.endsWith("_text.pdf", ignoreCase = true) }
                val chosen = if (nonTextPdfs.isNotEmpty()) nonTextPdfs else rawPdfNames

                val bookDir = pdfBookDir(bookId)
                chosen
                    .sortedWith(compareBy({ extractVolumeSortOrder(it.first) }, { it.first }))
                    .mapIndexed { index, (fileName, sizeBytes) ->
                        val localFile = File(bookDir, sanitizeFileName(fileName))
                        val isDownloaded = localFile.exists() && localFile.length() > 1024L
                        val encodedSegments = fileName.split("/").joinToString("/") { seg ->
                            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                        }
                        val prettyName = buildVolumeDisplayTitle(fileName, index, chosen.size)
                        ArchiveVolume(
                            fileName = fileName,
                            displayTitle = prettyName,
                            downloadUrl = "https://archive.org/download/$archiveId/$encodedSegments",
                            sizeBytes = sizeBytes,
                            isDownloaded = isDownloaded,
                            localPath = if (isDownloaded) localFile.absolutePath else null
                        )
                    }
            }
        }

    suspend fun downloadArchiveVolume(
        book: IslamicBook,
        volume: ArchiveVolume,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val bookDir = pdfBookDir(book.id)
            val targetFile = File(bookDir, sanitizeFileName(volume.fileName))
            if (targetFile.exists() && targetFile.length() > 1024L) {
                onProgress(1f)
                return@runCatching targetFile
            }
            val tempFile = File(bookDir, "${sanitizeFileName(volume.fileName)}.part")
            val request = Request.Builder()
                .url(volume.downloadUrl)
                .header("User-Agent", "HidayatLibraryReader/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("تعذّر تحميل الملف (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("استجابة التحميل فارغة")
                val total = body.contentLength().takeIf { it > 0L } ?: volume.sizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var verifiedPdfHeader = false
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (!verifiedPdfHeader) {
                                if (!NetworkResilienceRegistry.isValidPdfHeader(buffer, read)) {
                                    throw IllegalStateException("الملف المستلم ليس بصيغة PDF صالحة")
                                }
                                verifiedPdfHeader = true
                            }
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 0.99f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() <= 1024L) {
                tempFile.delete()
                throw IllegalStateException("الملف المحمّل غير مكتمل")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            targetFile
        }.onFailure {
            runCatching {
                File(pdfBookDir(book.id), "${sanitizeFileName(volume.fileName)}.part").delete()
            }
        }
    }

    suspend fun deleteDownloadedBookFiles(book: IslamicBook) = withContext(Dispatchers.IO) {
        parsedHadithBookCache.remove(book.id)
        when (book.sourceType) {
            LibrarySourceType.ARCHIVE_PDF -> pdfBookDir(book.id).deleteRecursively()
            LibrarySourceType.TAFSIR_API -> File(rootDir, "tafsir/${book.sourceKey}").deleteRecursively()
            LibrarySourceType.HADITH_SECTION_API -> File(rootDir, "hadith_sections/${book.sourceKey}").deleteRecursively()
            LibrarySourceType.HADITH_JSON_API -> hadithJsonFile(book.id).delete()
            LibrarySourceType.WIKISOURCE_BOOK -> {
                File(rootDir, "wikisource/${book.id}").deleteRecursively()
                pdfBookDir(book.id).deleteRecursively()
            }
        }
    }

    internal fun parseTafsirJson(raw: String): List<BookTextEntry> {
        val trimmed = raw.trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("ayahs")
                ?: throw IllegalStateException("بيانات التفسير غير مكتملة")
            else -> throw IllegalStateException("صيغة التفسير المستلمة غير صالحة")
        }

        val entries = mutableListOf<BookTextEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val ayahNum = obj.optInt("ayah", i + 1)
            val text = cleanHtmlText(obj.optString("text", ""))
            if (text.isNotBlank()) {
                entries.add(
                    BookTextEntry(
                        number = ayahNum.toString(),
                        heading = "الآية $ayahNum",
                        body = text
                    )
                )
            }
        }
        return entries
    }

    private fun loadTafsirSurah(slug: String, surahNumber: Int): List<BookTextEntry> {
        val cached = tafsirFile(slug, surahNumber)
        if (cached.exists() && cached.length() > 10L) {
            val cachedEntries = runCatching { parseTafsirJson(cached.readText()) }
                .onFailure { cached.delete() }
                .getOrNull()
            if (!cachedEntries.isNullOrEmpty()) return cachedEntries
        }

        val fetched = fetchStringWithFallbacks(
            listOf(
                "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$surahNumber.json",
                "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/$slug/$surahNumber.json"
            )
        )
        val entries = parseTafsirJson(fetched)
        if (entries.isNotEmpty()) {
            writeTextAtomically(cached, fetched)
        }
        return entries
    }

    private fun loadHadithApiSections(bookKey: String): List<BookChapter> {
        val infoCache = hadithInfoFile()
        val cachedJson = if (infoCache.exists() && infoCache.length() > 200L) {
            runCatching { JSONObject(infoCache.readText()) }
                .onFailure { infoCache.delete() }
                .getOrNull()
        } else null

        val infoJson = cachedJson ?: run {
            val fetched = fetchStringWithFallbacks(
                listOf(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/info.json",
                    "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/info.json"
                )
            )
            val parsed = JSONObject(fetched)
            if (parsed.length() > 0) {
                writeTextAtomically(infoCache, fetched)
            }
            parsed
        }
        val bookObj = infoJson.optJSONObject(bookKey) ?: return defaultSingleSection(bookKey)
        val meta = bookObj.optJSONObject("metadata") ?: return defaultSingleSection(bookKey)
        val sectionsObj = meta.optJSONObject("sections") ?: return defaultSingleSection(bookKey)
        val detailsObj = meta.optJSONObject("section_details")

        val keys = sectionsObj.keys().asSequence().toList()
            .sortedWith(compareBy { it.toIntOrNull() ?: Int.MAX_VALUE })

        val chapters = mutableListOf<BookChapter>()
        for (key in keys) {
            val rawTitle = sectionsObj.optString(key, "").trim()
            if (key == "0" && rawTitle.isBlank()) continue
            val secNum = key.toIntOrNull() ?: continue
            val detail = detailsObj?.optJSONObject(key)
            val firstNum = detail?.optInt("hadithnumber_first", 0) ?: 0
            val lastNum = detail?.optInt("hadithnumber_last", 0) ?: 0
            val rangeHint = if (firstNum > 0 && lastNum >= firstNum) {
                "الأحاديث $firstNum - $lastNum"
            } else {
                ""
            }
            val localizedTitle = localizeHadithSectionTitle(bookKey, secNum, rawTitle)
            chapters.add(
                BookChapter(
                    id = key,
                    number = secNum,
                    titleAr = localizedTitle,
                    subtitle = rangeHint
                )
            )
        }
        return chapters.ifEmpty { defaultSingleSection(bookKey) }
    }

    private fun defaultSingleSection(bookKey: String): List<BookChapter> = listOf(
        BookChapter(
            id = "1",
            number = 1,
            titleAr = when (bookKey) {
                "nawawi" -> "متن الأربعين النووية كاملًا"
                "qudsi" -> "الأحاديث القدسية المختارة"
                "dehlawi" -> "الأربعون في مباني الإسلام"
                else -> "الكتاب الأول"
            }
        )
    )

    internal fun parseHadithSectionJson(raw: String): List<BookTextEntry> {
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("hadiths")
            ?: throw IllegalStateException("بيانات قسم الحديث غير مكتملة")
        val entries = mutableListOf<BookTextEntry>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val num = item.optInt("hadithnumber", i + 1)
            val text = cleanHtmlText(item.optString("text", ""))
            if (text.isNotBlank()) {
                entries.add(
                    BookTextEntry(
                        number = num.toString(),
                        heading = "حديث رقم $num",
                        body = text
                    )
                )
            }
        }
        return entries
    }

    private fun loadHadithApiSectionEntries(bookKey: String, sectionId: String): List<BookTextEntry> {
        val cached = hadithSectionFile(bookKey, sectionId)
        if (cached.exists() && cached.length() > 15L) {
            val cachedEntries = runCatching { parseHadithSectionJson(cached.readText()) }
                .onFailure { cached.delete() }
                .getOrNull()
            if (cachedEntries != null) return cachedEntries
        }

        val fetched = fetchStringWithFallbacks(
            listOf(
                "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-$bookKey/sections/$sectionId.json",
                "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions/ara-$bookKey/sections/$sectionId.json"
            )
        )
        val entries = parseHadithSectionJson(fetched)
        if (entries.isNotEmpty()) {
            writeTextAtomically(cached, fetched)
        }
        return entries
    }

    internal fun parseHadithJsonBookInternal(raw: String): Pair<List<BookChapter>, Map<Int, List<BookTextEntry>>> {
        val root = JSONObject(raw)
        val chaptersArr = root.optJSONArray("chapters") ?: JSONArray()
        val hadithsArr = root.optJSONArray("hadiths") ?: JSONArray()
        if (chaptersArr.length() == 0 && hadithsArr.length() == 0) {
            throw IllegalStateException("ملف الحديث المستلم فارغ أو غير صالح")
        }

        val groupedEntries = HashMap<Int, MutableList<BookTextEntry>>(chaptersArr.length().coerceAtLeast(16))
        for (i in 0 until hadithsArr.length()) {
            val h = hadithsArr.optJSONObject(i) ?: continue
            val chId = h.optInt("chapterId", -1)
            if (chId < 0) continue
            val idInBook = h.optInt("idInBook", h.optInt("id", i + 1))
            val arabicText = cleanHtmlText(h.optString("arabic", ""))
            if (arabicText.isNotBlank()) {
                groupedEntries.getOrPut(chId) { mutableListOf() }.add(
                    BookTextEntry(
                        number = idInBook.toString(),
                        heading = "حديث رقم $idInBook",
                        body = arabicText
                    )
                )
            }
        }

        val chapters = mutableListOf<BookChapter>()
        for (i in 0 until chaptersArr.length()) {
            val ch = chaptersArr.optJSONObject(i) ?: continue
            val id = ch.optInt("id", i + 1)
            val arabic = ch.optString("arabic", "").trim().ifBlank {
                ch.optString("english", "الباب $id")
            }
            val count = groupedEntries[id]?.size ?: 0
            chapters.add(
                BookChapter(
                    id = id.toString(),
                    number = id,
                    titleAr = arabic,
                    subtitle = if (count > 0) "$count حديث" else ""
                )
            )
        }
        return chapters to groupedEntries
    }

    private fun getOrLoadParsedHadithJsonBook(book: IslamicBook): ParsedHadithJsonBook {
        parsedHadithBookCache.get(book.id)?.let { return it }

        val cached = hadithJsonFile(book.id)
        if (cached.exists() && cached.length() > 100L) {
            val fromDisk = runCatching {
                val (chapters, entriesMap) = parseHadithJsonBookInternal(cached.readText())
                ParsedHadithJsonBook(chapters, entriesMap)
            }.onFailure {
                cached.delete()
            }.getOrNull()
            if (fromDisk != null) {
                parsedHadithBookCache.put(book.id, fromDisk)
                return fromDisk
            }
        }

        val fetched = fetchStringWithFallbacks(
            listOf(
                "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_book/${book.sourceKey}",
                "https://raw.githubusercontent.com/AhmedBaset/hadith-json/main/db/by_book/${book.sourceKey}"
            )
        )
        val (chapters, entriesMap) = parseHadithJsonBookInternal(fetched)
        writeTextAtomically(cached, fetched)
        return ParsedHadithJsonBook(chapters, entriesMap).also {
            parsedHadithBookCache.put(book.id, it)
        }
    }

    private fun loadHadithJsonChapters(book: IslamicBook): List<BookChapter> =
        getOrLoadParsedHadithJsonBook(book).chapters

    private fun loadHadithJsonChapterEntries(book: IslamicBook, chapterNumber: Int): List<BookTextEntry> =
        getOrLoadParsedHadithJsonBook(book).entriesByChapter[chapterNumber].orEmpty()

    private fun loadWikisourceChapters(book: IslamicBook): List<BookChapter> {
        return if (book.id == "book_qisas_anbiya_ibn_kathir") {
            com.example.data.ProphetsStoriesData.chapters.map { it.chapter }
        } else {
            listOf(
                BookChapter(
                    id = "main",
                    number = 1,
                    titleAr = book.title,
                    subtitle = book.subCategory
                )
            )
        }
    }

    private fun loadWikisourceChapterEntries(
        book: IslamicBook,
        chapter: BookChapter,
        forceRefresh: Boolean
    ): List<BookTextEntry> {
        val spec = if (book.id == "book_qisas_anbiya_ibn_kathir") {
            com.example.data.ProphetsStoriesData.specForChapterId(chapter.id)
        } else null

        val cachedFile = wikisourceChapterFile(book.id, chapter.id)
        if (!forceRefresh && cachedFile.exists() && cachedFile.length() > 80L) {
            val cachedEntries = WikisourceParser.deserializeEntriesFromJson(cachedFile.readText())
            if (cachedEntries.isNotEmpty()) {
                return buildWikisourceFinalEntries(spec, cachedEntries)
            }
        }

        val fetchedEntries = runCatching {
            fetchWikisourceEntriesLive(book.sourceKey, spec)
        }.getOrDefault(emptyList())

        if (fetchedEntries.size >= 2) {
            runCatching { cachedFile.writeText(WikisourceParser.serializeEntriesToJson(fetchedEntries)) }
            return buildWikisourceFinalEntries(spec, fetchedEntries)
        }

        return if (spec != null) {
            com.example.data.ProphetsStoriesData.offlineVerifiedEntries(spec)
        } else {
            emptyList()
        }
    }

    private fun buildWikisourceFinalEntries(
        spec: com.example.data.ProphetStoryChapterSpec?,
        proseEntries: List<BookTextEntry>
    ): List<BookTextEntry> {
        if (spec == null) return proseEntries
        val headerAnchor = BookTextEntry(
            number = "آية",
            heading = "الشاهد القرآني — ${spec.anchorVerseReference}",
            body = "${spec.anchorQuranVerse}\n\n${spec.verifiedOverview}"
        )
        return listOf(headerAnchor) + proseEntries
    }

    private fun fetchWikisourceEntriesLive(
        rootPage: String,
        spec: com.example.data.ProphetStoryChapterSpec?
    ): List<BookTextEntry> {
        val candidates = LinkedHashSet<String>()
        if (spec != null) {
            candidates.addAll(spec.wikisourcePageHints)
        }
        candidates.add(rootPage)

        for (page in candidates) {
            val html = fetchMediaWikiParseHtml(page) ?: continue
            // If root or part index page has direct subpage links matching this prophet, follow best link first
            if (spec != null && (page == rootPage || page.endsWith("الجزء_الأول") || page.endsWith("الجزء_الثاني"))) {
                val subLinks = WikisourceParser.extractWikisourceSubpageLinks(html, rootPage)
                val matchingSubpage = subLinks.firstOrNull { link ->
                    val normLink = ArabicSearchNormalizer.normalize(link.replace('_', ' '))
                    spec.searchKeywords.any { kw -> normLink.contains(ArabicSearchNormalizer.normalize(kw)) }
                }
                if (matchingSubpage != null) {
                    val subHtml = fetchMediaWikiParseHtml(matchingSubpage)
                    if (!subHtml.isNullOrBlank()) {
                        val subEntries = WikisourceParser.parseHtmlToEntries(subHtml, emptyList())
                        if (subEntries.size >= 2) return subEntries
                    }
                }
            }

            val keywords = if (page.endsWith("الجزء_الأول") || page.endsWith("الجزء_الثاني") || page == rootPage) {
                spec?.searchKeywords ?: emptyList()
            } else emptyList()

            val parsed = WikisourceParser.parseHtmlToEntries(html, keywords)
            if (parsed.size >= 2) return parsed
        }
        return emptyList()
    }

    private fun fetchMediaWikiParseHtml(pageTitle: String): String? {
        val encoded = URLEncoder.encode(pageTitle, "UTF-8")
        val url = "https://ar.wikisource.org/w/api.php?action=parse&format=json&prop=text&redirects=1&page=$encoded"
        val raw = runCatching { fetchStringWithFallbacks(listOf(url)) }.getOrNull() ?: return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (json.has("error")) return null
        val parseObj = json.optJSONObject("parse") ?: return null
        val textObj = parseObj.optJSONObject("text") ?: return null
        return textObj.optString("*", "").takeIf { it.isNotBlank() }
    }

    private fun fetchStringWithFallbacks(urls: List<String>): String {
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HidayatLibraryReader/1.0 (Android)")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (!body.isNullOrBlank()) return body
                    } else {
                        lastError = IllegalStateException("HTTP ${response.code} for $url")
                    }
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("تعذّر الاتصال بالمصدر")
    }

    private fun cleanHtmlText(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun extractVolumeSortOrder(fileName: String): Int {
        val base = fileName.substringAfterLast('/').substringBeforeLast('.')
        val nums = Regex("\\d+").findAll(base).mapNotNull { it.value.toIntOrNull() }.toList()
        return nums.lastOrNull() ?: Int.MAX_VALUE
    }

    private fun buildVolumeDisplayTitle(fileName: String, index: Int, total: Int): String {
        if (total == 1) return "الكتاب كاملًا (نسخة مصورة)"
        val base = fileName.substringAfterLast('/').substringBeforeLast('.')
        val num = Regex("\\d+").findAll(base).mapNotNull { it.value.toIntOrNull() }.lastOrNull()
        return when {
            base.contains("intro", ignoreCase = true) || base.contains("muqad", ignoreCase = true) || num == 0 ->
                "المقدمة والفهارس"
            num != null -> "المجلد / الجزء $num"
            else -> "الجزء ${index + 1}"
        }
    }

    private fun localizeHadithSectionTitle(bookKey: String, sectionNum: Int, fallback: String): String {
        if (bookKey == "nawawi") return "الأربعون النووية (٤٢ حديثًا)"
        if (bookKey == "qudsi") return "الأربعون القدسية"
        if (bookKey == "dehlawi") return "الأربعون للدهلوي"

        val commonMap = mapOf(
            "Revelation" to "كتاب بدء الوحي",
            "Belief" to "كتاب الإيمان",
            "Knowledge" to "كتاب العلم",
            "Ablutions (Wudu')" to "كتاب الوضوء",
            "Bathing (Ghusl)" to "كتاب الغسل",
            "Menstrual Periods" to "كتاب الحيض",
            "Rubbing hands and feet with dust (Tayammum)" to "كتاب التيمم",
            "Prayers (Salat)" to "كتاب الصلاة",
            "Times of the Prayers" to "كتاب مواقيت الصلاة",
            "Call to Prayers (Adhaan)" to "كتاب الأذان",
            "Friday Prayer" to "كتاب الجمعة",
            "Fear Prayer" to "كتاب صلاة الخوف",
            "The Two Festivals (Eids)" to "كتاب العيدين",
            "Witr Prayer" to "كتاب الوتر",
            "Invoking Allah for Rain (Istisqaa)" to "كتاب الاستسقاء",
            "Eclipses" to "كتاب الكسوف",
            "Prostration During Recital of Qur'an" to "كتاب سجود القرآن",
            "Shortening the Prayers (At-Taqseer)" to "كتاب تقصير الصلاة",
            "Prayer at Night (Tahajjud)" to "كتاب التهجد",
            "Virtues of Prayer at Masjid Makkah and Madinah" to "كتاب فضل الصلاة في مسجد مكة والمدينة",
            "Actions while Praying" to "كتاب العمل في الصلاة",
            "Forgetfulness in Prayer" to "كتاب السهو",
            "Funerals (Al-Janaa'iz)" to "كتاب الجنائز",
            "Obligatory Charity Tax (Zakat)" to "كتاب الزكاة",
            "Hajj (Pilgrimage)" to "كتاب الحج",
            "`Umrah (Minor pilgrimage)" to "كتاب العمرة",
            "Pilgrims Prevented from Completing the Pilgrimage" to "كتاب المحصر",
            "Penalty of Hunting while on Pilgrimage" to "كتاب جزاء الصيد",
            "Virtues of Madinah" to "كتاب فضائل المدينة",
            "Fasting" to "كتاب الصوم",
            "Praying at Night in Ramadaan (Taraweeh)" to "كتاب صلاة التراويح",
            "Virtues of the Night of Qadr" to "كتاب فضل ليلة القدر",
            "Retiring to a Mosque for Remembrance of Allah (I'tikaf)" to "كتاب الاعتكاف",
            "Sales and Trade" to "كتاب البيوع",
            "Sales in which a Price is paid for Goods to be Delivered Later (As-Salam)" to "كتاب السلم",
            "Shuf'a" to "كتاب الشفعة",
            "Hiring" to "كتاب الإجارة",
            "Transference of a Debt from One Person to Another (Al-Hawaala)" to "كتاب الحوالة",
            "Representation, Authorization, Business by Proxy" to "كتاب الوكالة",
            "Agriculture" to "كتاب المزارعة",
            "Distribution of Water" to "كتاب المساقاة",
            "Loans, Payment of Loans, Freezing of Property, Bankruptcy" to "كتاب الاستقراض وأداء الديون",
            "Khusoomaat" to "كتاب الخصومات",
            "Lost Things Picked up by Someone (Luqatah)" to "كتاب اللقطة",
            "Oppressions" to "كتاب المظالم",
            "Partnership" to "كتاب الشركة",
            "Mortgaging" to "كتاب الرهن",
            "Manumission of Slaves" to "كتاب العتق",
            "Gifts" to "كتاب الهبة",
            "Witnesses" to "كتاب الشهادات",
            "Peacemaking" to "كتاب الصلح",
            "Conditions" to "كتاب الشروط",
            "Wills and Testaments (Wasaayaa)" to "كتاب الوصايا",
            "Fighting for the Cause of Allah (Jihaad)" to "كتاب الجهاد والسير",
            "One-fifth of Booty to the Cause of Allah (Khumus)" to "كتاب فرض الخمس",
            "Jizyah and Mawaada'ah" to "كتاب الجزية والموادعة",
            "Beginning of Creation" to "كتاب بدء الخلق",
            "Prophets" to "كتاب أحاديث الأنبياء",
            "Virtues and Merits of the Prophet (pbuh) and his Companions" to "كتاب المناقب",
            "Companions of the Prophet" to "كتاب فضائل أصحاب النبي ﷺ",
            "Merits of the Helpers in Madinah (Ansaar)" to "كتاب مناقب الأنصار",
            "Military Expeditions led by the Prophet (pbuh) (Al-Maghaazi)" to "كتاب المغازي",
            "Prophetic Commentary on the Qur'an (Tafseer of the Prophet (pbuh))" to "كتاب التفسير",
            "Virtues of the Qur'an" to "كتاب فضائل القرآن",
            "Wedlock, Marriage (Nikaah)" to "كتاب النكاح",
            "Divorce" to "كتاب الطلاق",
            "Supporting the Family" to "كتاب النفقات",
            "Food, Meals" to "كتاب الأطعمة",
            "Sacrifice on Occasion of Birth (`Aqiqa)" to "كتاب العقيقة",
            "Hunting, Slaughtering" to "كتاب الذبائح والصيد",
            "Al-Adha Festival Sacrifice (Adaahi)" to "كتاب الأضاحي",
            "Drinks" to "كتاب الأشربة",
            "Patients" to "كتاب المرضى",
            "Medicine" to "كتاب الطب",
            "Dress" to "كتاب اللباس",
            "Good Manners and Form (Al-Adab)" to "كتاب الأدب",
            "Asking Permission" to "كتاب الاستئذان",
            "Invocations" to "كتاب الدعوات",
            "To make the Heart Tender (Ar-Riqaq)" to "كتاب الرقاق",
            "Divine Will (Al-Qadar)" to "كتاب القدر",
            "Oaths and Vows" to "كتاب الأيمان والنذور",
            "Expiation for Unfulfilled Oaths" to "كتاب كفارات الأيمان",
            "Laws of Inheritance (Al-Faraa'id)" to "كتاب الفرائض",
            "Limits and Punishments set by Allah (Hudood)" to "كتاب الحدود",
            "Blood Money (Ad-Diyat)" to "كتاب الديات",
            "Apostates" to "كتاب استتابة المرتدين",
            "Saying Something under Compulsion (Ikraah)" to "كتاب الإكراه",
            "Tricks" to "كتاب الحيل",
            "Interpretation of Dreams" to "كتاب التعبير",
            "Afflictions and the End of the World" to "كتاب الفتن",
            "Judgments (Ahkaam)" to "كتاب الأحكام",
            "Wishes" to "كتاب التمني",
            "Accepting Information Given by a Truthful Person" to "كتاب أخبار الآحاد",
            "Holding Fast to the Qur'an and Sunnah" to "كتاب الاعتصام بالكتاب والسنة",
            "Oneness, Uniqueness of Allah (Tawheed)" to "كتاب التوحيد",
            "Purification" to "كتاب الطهارة",
            "Prayer" to "كتاب الصلاة",
            "Zakat" to "كتاب الزكاة",
            "Pilgrimage" to "كتاب الحج",
            "Marriage" to "كتاب النكاح",
            "Introduction" to "المقدمة"
        )

        val mapped = commonMap[fallback]
        return mapped ?: if (fallback.isNotBlank()) "الكتاب $sectionNum: $fallback" else "الكتاب رقم $sectionNum"
    }
}
