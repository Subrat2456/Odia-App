package com.subrat.odiasahityayuga.data.importer

import com.subrat.odiasahityayuga.data.entities.LiteraryWorkEntity
import com.subrat.odiasahityayuga.data.entities.WriterEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

object ComprehensiveWorksBuilder {

    fun splitWorksOutsideParens(summary: String): List<String> {
        if (summary.isBlank() || summary.trim() == NO_DATA) return emptyList()
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        for (ch in summary) {
            when (ch) {
                '(' -> {
                    depth++
                    current.append(ch)
                }
                ')' -> {
                    if (depth > 0) depth--
                    current.append(ch)
                }
                ',', ';' -> {
                    if (depth == 0) {
                        val cleaned = current.toString().trim()
                        if (cleaned.isNotBlank() && cleaned != NO_DATA) result.add(cleaned)
                        current.clear()
                    } else {
                        current.append(ch)
                    }
                }
                else -> current.append(ch)
            }
        }
        val tail = current.toString().trim()
        if (tail.isNotBlank() && tail != NO_DATA) result.add(tail)
        return result.distinct()
    }

    fun workIdFor(writerId: String, workTitle: String): String {
        val norm = normalizeTitleKey(workTitle)
        var hash = 0L
        for (ch in norm) {
            hash = hash * 31L + ch.code.toLong()
        }
        val unsignedHex = (hash and 0x7FFFFFFFL).toString(16).padStart(6, '0')
        return "${writerId}_wk_$unsignedHex"
    }

    private fun normalizeTitleKey(raw: String): String {
        val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
        return nfc
            .replace("‘", "")
            .replace("’", "")
            .replace("'", "")
            .replace("\"", "")
            .replace("(", " ")
            .replace(")", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private fun stripParenthetical(raw: String): String {
        return raw.replace(Regex("\\(.*?\\)"), "").trim()
    }

    fun buildWorksAndLinkWriters(
        allWriters: List<WriterEntity>,
        existingWorks: List<LiteraryWorkEntity>,
        verificationDate: String
    ): Pair<List<LiteraryWorkEntity>, List<WriterEntity>> {
        val allWorksMap = linkedMapOf<String, LiteraryWorkEntity>()
        existingWorks.forEach { allWorksMap[it.id] = it }

        val existingByWriter = existingWorks.groupBy { it.writerId }

        fun findMatchingExistingId(writerId: String, title: String): String? {
            val candidates = existingByWriter[writerId].orEmpty()
            if (candidates.isEmpty()) return null
            val normTitle = normalizeTitleKey(title)
            val baseTitle = normalizeTitleKey(stripParenthetical(title))
            return candidates.firstOrNull { wk ->
                val wkNorm = normalizeTitleKey(wk.titleOdia)
                val wkBase = normalizeTitleKey(stripParenthetical(wk.titleOdia))
                wkNorm == normTitle ||
                    wkBase == baseTitle ||
                    (baseTitle.length >= 4 && (wkBase.contains(baseTitle) || baseTitle.contains(wkBase))) ||
                    (writerId == "jagannath_das" && normTitle.contains("ଭାଗବତ") && wk.id == "odia_bhagabata") ||
                    (writerId == "fakir_mohan_senapati" && normTitle.contains("ଗୁଣ୍ଠ") && wk.id == "chha_mana_atha_guntha") ||
                    (writerId == "sarala_das" && normTitle.contains("ମହାଭାରତ") && wk.id == "sarala_mahabharata") ||
                    (writerId == "balaram_das" && (normTitle.contains("ରାମାୟଣ") || normTitle.contains("ଦାଣ୍ଡି")) && wk.id == "jagamohana_ramayana") ||
                    (writerId == "baladeva_rath" && normTitle.contains("ଚମ୍ପୂ") && wk.id == "kishora_chandrananda_champu") ||
                    (writerId == "gopabandhu_das" && normTitle.contains("ବନ୍ଦୀର") && wk.id == "bandira_atmakatha")
            }?.id
        }

        val updatedWriters = allWriters.map { writer ->
            val bibArray = runCatching { JSONArray(writer.bibliographyJson) }.getOrNull() ?: JSONArray()
            val titlesSeenForWriter = mutableSetOf<String>()

            // 1. Ensure every bibliography item resolves to an actual LiteraryWorkEntity
            for (i in 0 until bibArray.length()) {
                val obj = bibArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                titlesSeenForWriter.add(normalizeTitleKey(title))

                val currentLinked = obj.optString("linkedWorkId").trim()
                val resolvedId = when {
                    currentLinked.isNotBlank() && allWorksMap.containsKey(currentLinked) -> currentLinked
                    else -> findMatchingExistingId(writer.id, title)
                        ?: currentLinked.ifBlank { workIdFor(writer.id, title) }
                }

                obj.put("linkedWorkId", resolvedId)
                if (!allWorksMap.containsKey(resolvedId)) {
                    val genre = obj.optString("category").ifBlank {
                        writer.primaryGenres.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "ସାହିତ୍ୟ କୃତି" }
                    }
                    val pubYear = obj.optString("year").ifBlank { writer.lifespanOdia }
                    val publisher = obj.optString("publisher").ifBlank { writer.periodNameOdia }
                    val theme = obj.optString("theme").ifBlank { writer.literaryPhilosophy }
                    val importance = obj.optString("importance").ifBlank { "${writer.nameOdia}ଙ୍କ ଉଲ୍ଲେଖନୀୟ ରଚନା" }
                    allWorksMap[resolvedId] = createWorkEntity(
                        workId = resolvedId,
                        writer = writer,
                        title = title,
                        genre = genre,
                        year = pubYear,
                        publisher = publisher,
                        theme = theme,
                        importance = importance,
                        verificationDate = verificationDate
                    )
                }
            }

            // 2. Also ensure majorWorksSummary titles have LiteraryWorkEntity records
            val summaryTitles = splitWorksOutsideParens(writer.majorWorksSummary)
            val fallbackTitles = if (summaryTitles.isEmpty() && bibArray.length() == 0 && existingByWriter[writer.id].isNullOrEmpty()) {
                listOf("${writer.nameOdia}ଙ୍କ ପ୍ରତିନିଧି ରଚନାବଳୀ")
            } else {
                summaryTitles
            }

            val defaultGenre = writer.primaryGenres.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "ସାହିତ୍ୟ କୃତି" }
            fallbackTitles.forEach { rawTitle ->
                val norm = normalizeTitleKey(rawTitle)
                if (norm in titlesSeenForWriter) return@forEach
                titlesSeenForWriter.add(norm)
                val matchedExisting = findMatchingExistingId(writer.id, rawTitle)
                val targetId = matchedExisting ?: workIdFor(writer.id, rawTitle)
                if (!allWorksMap.containsKey(targetId)) {
                    allWorksMap[targetId] = createWorkEntity(
                        workId = targetId,
                        writer = writer,
                        title = rawTitle,
                        genre = defaultGenre,
                        year = writer.lifespanOdia,
                        publisher = writer.periodNameOdia,
                        theme = writer.literaryPhilosophy,
                        importance = "${writer.nameOdia}ଙ୍କ ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ ସାହିତ୍ୟ କୃତି",
                        verificationDate = verificationDate
                    )
                }
            }

            writer.copy(bibliographyJson = bibArray.toString())
        }

        return allWorksMap.values.toList() to updatedWriters
    }

    private fun createWorkEntity(
        workId: String,
        writer: WriterEntity,
        title: String,
        genre: String,
        year: String,
        publisher: String,
        theme: String,
        importance: String,
        verificationDate: String
    ): LiteraryWorkEntity {
        val titlePrefix = if (writer.literaryTitle != NO_DATA && writer.literaryTitle.isNotBlank()) {
            "${writer.literaryTitle} "
        } else ""
        val isAncientOrOld = writer.eraGroup in listOf("ANCIENT", "MEDIEVAL") || writer.birthYearSort <= 1900
        val domainNotice = if (isAncientOrOld) {
            "ସାର୍ବଜନୀନ ପ୍ରାଚୀନ/ଐତିହାସିକ କୃତି ପରମ୍ପରା (Public Domain) — ଶୈକ୍ଷିକ ବିଶ୍ଳେଷଣ।"
        } else {
            "ଶୈକ୍ଷିକ ସମୀକ୍ଷା ଓ ଗବେଷଣା ସାରାଂଶ (Copyright-Safe Academic Summary)।"
        }
        val cleanYear = year.ifBlank { writer.lifespanOdia.ifBlank { NO_DATA } }

        return LiteraryWorkEntity(
            id = workId,
            writerId = writer.id,
            writerNameOdia = "$titlePrefix${writer.nameOdia}".trim(),
            titleOdia = title,
            titleEnglish = title,
            genreOdia = genre,
            compositionYear = cleanYear,
            publicationYear = cleanYear,
            editionNotes = "${writer.periodNameOdia} ଅନ୍ତର୍ଗତ ପ୍ରାମାଣିକ କୃତି।",
            publisher = publisher.ifBlank { "ଓଡ଼ିଆ ସାହିତ୍ୟ ଅଭିଲେଖ" },
            isPublicDomain = isAncientOrOld,
            hasOriginalText = false,
            copyrightNotice = domainNotice,
            introduction = "‘$title’ ହେଉଛି ${writer.periodNameOdia}ର ବିଶିଷ୍ଟ ସ୍ରଷ୍ଟା $titlePrefix${writer.nameOdia} (${writer.lifespanOdia})ଙ୍କ '$genre' ବିଭାଗର ଏକ ଉଲ୍ଲେଖନୀୟ କୃତି। $theme",
            background = "ଏହି ରଚନାଟି ଓଡ଼ିଆ ସାହିତ୍ୟ ଇତିହାସର '${writer.periodNameOdia}' ଧାରା (${writer.influencesText.ifBlank { writer.periodNameOdia }})ର ସାମାଜିକ ଓ ସାଂସ୍କୃତିକ ପରିବେଶରେ ସୃଷ୍ଟ।",
            titleSignificance = "କୃତିର ଶୀର୍ଷକ ‘$title’ ଏହାର ମୂଳ ଭାବଧାରା, ବିଷୟବସ୍ତୁ ଏବଂ ସ୍ରଷ୍ଟାଙ୍କ '$genre' ଅଭିବ୍ୟକ୍ତିକୁ ସାର୍ଥକ ଭାବରେ ପ୍ରତିଫଳିତ କରେ।",
            coreTheme = theme.ifBlank { "${writer.nameOdia}ଙ୍କ ସାହିତ୍ୟିକ ଦର୍ଶନ ଓ ମାନବୀୟ ମୂଲ୍ୟବୋଧ।" },
            storySummary = "${writer.contributionDetailedText.ifBlank { writer.modeDetailedDiscussion }}\n\nବିଶେଷ କୃତି-ସନ୍ଦର୍ଭ: ‘$title’ — $importance",
            majorCharacters = "ଏହି କୃତିର ବର୍ଣ୍ଣନାତ୍ମକ ଓ ଭାବଗତ ସଂରଚନା '${writer.primaryGenres}' ପରମ୍ପରା ଅନୁଯାୟୀ ନିର୍ମିତ (ପାଠ୍ୟ-ବିଶ୍ଳେଷଣ ଆଧାରିତ)।",
            characterAnalysis = "${writer.comparisonWithContemporaries.ifBlank { writer.modeSimpleDiscussion }}",
            emotionalTheme = "${writer.literaryPhilosophy} — ଭାବଗତ ଗଭୀରତା ଓ ସାମାଜିକ ସମ୍ବେଦନଶୀଳତା।",
            rasaAndBhava = inferRasa(genre, writer.periodNameOdia),
            chhanda = inferChhanda(genre, writer.eraGroup),
            alankara = "ଉପମା, ରୂପକ, ଅନୁପ୍ରାସ ଓ ଯୁଗୋପଯୋଗୀ କଳାତ୍ମକ ଅଭିବ୍ୟକ୍ତି।",
            languageAndStyle = writer.languageAndStyleText.ifBlank {
                "${writer.periodNameOdia}ର ସୃଜନଶୀଳ, ପ୍ରାଞ୍ଜଳ ଓ ଅର୍ଥବୋଧକ ଓଡ଼ିଆ ଭାଷାଶୈଳୀ।"
            },
            symbolsAndImagery = "‘$title’ରେ ପ୍ରକୃତି, ସମାଜ ଓ ମାନବୀୟ ଅଭିଜ୍ଞତାର ପ୍ରତୀକାତ୍ମକ ଓ ଚିତ୍ରଧର୍ମୀ ପ୍ରତିଫଳନ ଦେଖାଯାଏ।",
            socialConsciousness = "${writer.periodNameOdia} ସମୟର ସାମାଜିକ, ସାଂସ୍କୃତିକ ଓ ନୈତିକ ବାସ୍ତବତାର ପ୍ରତିଫଳନ।",
            philosophicalConsciousness = writer.philosophyDetailedText.ifBlank { writer.literaryPhilosophy },
            humanValues = "ସତ୍ୟ, କରୁଣା, ମାନବୀୟ ମର୍ଯ୍ୟାଦା, ସୃଜନଶୀଳତା ଓ ସାଂସ୍କୃତିକ ଚେତନା।",
            literaryImportance = "$importance। ${writer.contributionDetailedText}",
            criticalEvaluation = writer.criticOpinionsText.ifBlank {
                "ଓଡ଼ିଆ ସାହିତ୍ୟର ପ୍ରାମାଣିକ ଇତିହାସରେ $titlePrefix${writer.nameOdia}ଙ୍କ ‘$title’ ଏକ ସ୍ମରଣୀୟ ସୃଷ୍ଟି ଭାବରେ ମୂଲ୍ୟାୟିତ।"
            },
            limitations = writer.limitationsText.ifBlank {
                "ବିସ୍ତୃତ ପାଠ-ସଂସ୍କରଣ ଓ ପୋଥି/ଗ୍ରନ୍ଥାବଳୀ ସନ୍ଦର୍ଭ ପାଇଁ ମୂଳ ପ୍ରକାଶିତ ଗ୍ରନ୍ଥ ବା ଅଭିଲେଖାଗାର ଦେଖନ୍ତୁ।"
            },
            conclusion = "ସାମଗ୍ରିକ ଭାବରେ ‘$title’ ଓଡ଼ିଆ '$genre' ସାହିତ୍ୟର ଏକ ମୂଲ୍ୟବାନ ରଚନା, ଯାହା +୨, +୩, ସ୍ନାତକୋତ୍ତର ଓ UGC NET ଅଧ୍ୟୟନ ପାଇଁ ଉପଯୋଗୀ।",
            referencesText = writer.referencesText.ifBlank {
                "୧. ଡ. ମାୟାଧର ମାନସିଂହ — ଓଡ଼ିଆ ସାହିତ୍ୟର ଇତିହାସ\n୨. ଓଡ଼ିଶା ସାହିତ୍ୟ ଏକାଡେମୀ — ଓଡ଼ିଆ ଲେଖକ ପରିଚୟ"
            },
            verificationDate = verificationDate
        )
    }

    private fun inferRasa(genre: String, period: String): String = when {
        genre.contains("ଭକ୍ତି") || period.contains("ଭକ୍ତି") || period.contains("ପଞ୍ଚସଖା") -> "ଭକ୍ତି ରସ ଓ ଶାନ୍ତ ରସ"
        genre.contains("ରୀତି") || period.contains("ରୀତି") -> "ଶୃଙ୍ଗାର, କରୁଣ ଓ ଅଦ୍ଭୁତ ରସ"
        genre.contains("ବ୍ୟଙ୍ଗ") || genre.contains("ହାସ୍ୟ") -> "ହାସ୍ୟ ଓ ବ୍ୟଙ୍ଗ ରସ"
        genre.contains("ନାଟକ") -> "କରୁଣ, ବୀର ଓ ଶାନ୍ତ ରସ (ନାଟ୍ୟରସ)"
        else -> "ଶାନ୍ତ, କରୁଣ ଓ ଜୀବନବୋଧାତ୍ମକ ରସ"
    }

    private fun inferChhanda(genre: String, eraGroup: String): String = when {
        genre.contains("ଉପନ୍ୟାସ") || genre.contains("ଗଳ୍ପ") || genre.contains("ପ୍ରବନ୍ଧ") || genre.contains("ଗଦ୍ୟ") || genre.contains("ସମାଲୋଚନା") || genre.contains("ଆତ୍ମଜୀବନୀ") ->
            "ଆଧୁନିକ ଓଡ଼ିଆ ଗଦ୍ୟଶୈଳୀ (Prose)"
        genre.contains("ନାଟକ") -> "ନାଟ୍ୟ ସଂଳାପ ଓ ଗଦ୍ୟ-ପଦ୍ୟ"
        eraGroup == "ANCIENT" -> "ପ୍ରାଚୀନ ପଦାବଳୀ / ଦାଣ୍ଡିବୃତ୍ତ / ଚଉତିଶା ଛନ୍ଦ"
        eraGroup == "MEDIEVAL" -> "ନବାକ୍ଷରୀ / ଦାଣ୍ଡିବୃତ୍ତ / ଶାସ୍ତ୍ରୀୟ ଓଡ଼ିଶୀ ରାଗ-ଛାନ୍ଦ"
        else -> "ଆଧୁନିକ ଛନ୍ଦ / ମୁକ୍ତଛନ୍ଦ / ଗୀତିକାବ୍ୟ ଶୈଳୀ"
    }
}
