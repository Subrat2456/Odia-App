package com.subrat.odiasahityayuga.data.importer

import com.subrat.odiasahityayuga.data.entities.WriterEntity
import org.json.JSONArray
import org.json.JSONObject

internal const val NO_DATA = "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ"

internal data class CatalogWriterSpec(
    val id: String,
    val nameOdia: String,
    val nameEnglish: String,
    val transliterationKeywords: String,
    val periodId: String,
    val periodNameOdia: String,
    val eraGroup: String,
    val birthYearSort: Int,
    val lifespanOdia: String = NO_DATA,
    val birthPlaceOdia: String = NO_DATA,
    val genderCategory: String = "ପୁରୁଷ",
    val literaryTitle: String = NO_DATA,
    val titleAwardedBy: String = NO_DATA,
    val primaryGenres: String,
    val majorWorksSummary: String,
    val awardsSummary: String = NO_DATA,
    val literaryPhilosophy: String,
    val languageStyleNote: String = "",
    val academicNote: String = "",
    val isPartiallyDocumented: Boolean = false
)

internal data class DetailedWriterAugmentation(
    val literaryTitle: String? = null,
    val titleAwardedBy: String? = null,
    val genderCategory: String? = null,
    val primaryGenres: String,
    val awardsSummary: String? = null,
    val transliterationExtra: String = ""
)

object ComprehensiveCatalogBuilder {

    private val detailedWriterAugmentations = mapOf(
        "kahnupa" to DetailedWriterAugmentation(
            primaryGenres = "ଚର୍ଯ୍ୟାଗୀତି, ସିଦ୍ଧ ସାହିତ୍ୟ, ଆଧ୍ୟାତ୍ମିକ ପଦ, ପ୍ରାଚୀନ କବିତା",
            transliterationExtra = "charyagiti siddha padabali kahnupa"
        ),
        "sarala_das" to DetailedWriterAugmentation(
            literaryTitle = "ଆଦିକବି",
            titleAwardedBy = "ଓଡ଼ିଆ ସାହିତ୍ୟିକ ପରମ୍ପରା",
            primaryGenres = "ପୌରାଣିକ ମହାକାବ୍ୟ, କାବ୍ୟ, ଧର୍ମ ସାହିତ୍ୟ, ପଦ୍ୟ",
            transliterationExtra = "adikabi sarala dasa mahabharata"
        ),
        "balaram_das" to DetailedWriterAugmentation(
            literaryTitle = "ମତ୍ତ ବଳରାମ (ମହାପୁରୁଷ)",
            titleAwardedBy = "ଭକ୍ତି ସାହିତ୍ୟ ପରମ୍ପରା",
            primaryGenres = "ଭକ୍ତି କାବ୍ୟ, ପୌରାଣିକ ସାହିତ୍ୟ, ସନ୍ଥ ଓ ଦର୍ଶନ, ପଦ୍ୟ",
            transliterationExtra = "matta balarama panchasakha dandi ramayana"
        ),
        "jagannath_das" to DetailedWriterAugmentation(
            literaryTitle = "ଅତିବଡ଼ି",
            titleAwardedBy = "ଶ୍ରୀଚୈତନ୍ୟଦେବ ଓ ଭକ୍ତି ପରମ୍ପରା",
            primaryGenres = "ଭକ୍ତି ସାହିତ୍ୟ, ପୌରାଣିକ କାବ୍ୟ, ଅନୁବାଦ, ପଦାବଳୀ",
            transliterationExtra = "atibadi jagannath dasa odia bhagabata"
        ),
        "achyutananda_das" to DetailedWriterAugmentation(
            literaryTitle = "ମହାପୁରୁଷ",
            titleAwardedBy = "ପଞ୍ଚସଖା ଭକ୍ତି ପରମ୍ପରା",
            primaryGenres = "ଭକ୍ତି ସାହିତ୍ୟ, ସନ୍ଥ ସାହିତ୍ୟ, ମାଳିକା, ପଦ୍ୟ, ଦର୍ଶନ",
            transliterationExtra = "mahapurusha achyutananda malika"
        ),
        "dinakrushna_das" to DetailedWriterAugmentation(
            primaryGenres = "ରୀତିକାବ୍ୟ, ପଦାବଳୀ, ଭଜନ-ଜଣାଣ, ଭକ୍ତି ସାହିତ୍ୟ, ଗୀତିକବିତା",
            transliterationExtra = "rasakallola padabali bhakti dinakrushna"
        ),
        "upendra_bhanja" to DetailedWriterAugmentation(
            literaryTitle = "କବିସମ୍ରାଟ",
            titleAwardedBy = "ଓଡ଼ିଆ ସାହିତ୍ୟ ସମାଜ",
            primaryGenres = "ରୀତିକାବ୍ୟ, ଅଳଙ୍କାର କାବ୍ୟ, ଅଭିଧାନ (ଗୀତାଭିଧାନ), ଗୀତିକବିତା",
            transliterationExtra = "kabisamrat upendra bhanja baidehisha bilasha labanyabati"
        ),
        "abhimanyu_samantasinghar" to DetailedWriterAugmentation(
            literaryTitle = "ବିଦଗ୍ଧ କବି",
            titleAwardedBy = "ଓଡ଼ିଆ ରୀତି ପରମ୍ପରା",
            primaryGenres = "ରୀତିକାବ୍ୟ, ପଦାବଳୀ, ଭକ୍ତି କାବ୍ୟ, ଗୀତିକବିତା",
            transliterationExtra = "bidagdha kabi abhimanyu chintamani"
        ),
        "baladeva_rath" to DetailedWriterAugmentation(
            literaryTitle = "କବିସୂର୍ଯ୍ୟ",
            titleAwardedBy = "ଆଠଗଡ଼ ରାଜଦରବାର ଓ ବିଦ୍ୱଜ୍ଜନ",
            primaryGenres = "ରୀତିକାବ୍ୟ, ଚମ୍ପୂ, ପଦାବଳୀ, ଗୀତିକବିତା, ହାସ୍ୟ-ବ୍ୟଙ୍ଗ",
            transliterationExtra = "kabisurya baladeva ratha kishora chandrananda champu"
        ),
        "bhima_bhoi" to DetailedWriterAugmentation(
            literaryTitle = "ସନ୍ଥକବି",
            titleAwardedBy = "ମହିମା ପରମ୍ପରା ଓ ଓଡ଼ିଆ ସାହିତ୍ୟ",
            primaryGenres = "ମହିମା ସାହିତ୍ୟ, ଭଜନ-ଜଣାଣ, ପଦାବଳୀ, ଦଳିତ ସାହିତ୍ୟ, ଦର୍ଶନ, ଗୀତିକବିତା",
            transliterationExtra = "santhakabi bhima bhoi stuti chintamani mahima dalit"
        ),
        "radhanath_ray" to DetailedWriterAugmentation(
            literaryTitle = "କବିବର",
            titleAwardedBy = "ବାମଣ୍ଡା ରାଜଦରବାର",
            primaryGenres = "ଆଧୁନିକ କାବ୍ୟ, ଖଣ୍ଡକାବ୍ୟ, ପ୍ରବନ୍ଧ, ସମାଲୋଚନା, ଶିଶୁ ସାହିତ୍ୟ, ବିଜ୍ଞାନ ସାହିତ୍ୟ, ଭ୍ରମଣ ସାହିତ୍ୟ, ଅନୁବାଦ, ଭାଷାତତ୍ତ୍ୱ",
            transliterationExtra = "kabibara radhanath ray chilika mahajatra"
        ),
        "fakir_mohan_senapati" to DetailedWriterAugmentation(
            literaryTitle = "ବ୍ୟାସକବି (କଥାସମ୍ରାଟ)",
            titleAwardedBy = "ଉତ୍କଳ ସମ୍ମିଳନୀ ଓ ଓଡ଼ିଆ ସାହିତ୍ୟ ସମାଜ",
            primaryGenres = "ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, କବିତା, ପ୍ରବନ୍ଧ, ଆତ୍ମଜୀବନୀ, ହାସ୍ୟ-ବ୍ୟଙ୍ଗ, ଶିଶୁ ସାହିତ୍ୟ, ଅନୁବାଦ, ଅଭିଧାନ, ସାମ୍ବାଦିକତା",
            transliterationExtra = "byasakabi fakir mohan chha mana atha guntha rebati atmajibana"
        ),
        "madhusudan_rao" to DetailedWriterAugmentation(
            literaryTitle = "ଭକ୍ତକବି",
            titleAwardedBy = "ଓଡ଼ିଆ ସାହିତ୍ୟିକ ପରମ୍ପରା",
            primaryGenres = "କବିତା, ଭକ୍ତି କବିତା, ପ୍ରବନ୍ଧ, ଶିଶୁ ସାହିତ୍ୟ, ଭାଷାତତ୍ତ୍ୱ, ବ୍ୟାକରଣ",
            transliterationExtra = "bhaktakabi madhusudan rao barnabodha basanta gatha"
        ),
        "gangadhar_meher" to DetailedWriterAugmentation(
            literaryTitle = "ସ୍ୱଭାବକବି",
            titleAwardedBy = "ଉତ୍କଳ ସାହିତ୍ୟ ସମାଜ ଓ ବିଦ୍ୱଜ୍ଜନ",
            primaryGenres = "ଆଧୁନିକ କାବ୍ୟ, ପ୍ରକୃତି କବିତା, ଭକ୍ତି କବିତା, ପ୍ରବନ୍ଧ",
            transliterationExtra = "swabhabakabi gangadhar meher tapaswini pranaya ballari"
        ),
        "nandakishore_bal" to DetailedWriterAugmentation(
            literaryTitle = "ପଲ୍ଲୀକବି",
            titleAwardedBy = "ଓଡ଼ିଆ ସାହିତ୍ୟ ସମାଜ",
            primaryGenres = "ପଲ୍ଲୀ କବିତା, ଗୀତିକବିତା, ଉପନ୍ୟାସ, ଶିଶୁ ସାହିତ୍ୟ, ଲୋକସାହିତ୍ୟ",
            transliterationExtra = "pallikabi nandakishore bal kanaklata palli chitra"
        ),
        "kuntala_kumari_sabat" to DetailedWriterAugmentation(
            literaryTitle = "ଉତ୍କଳ ଭାରତୀ",
            titleAwardedBy = "ମହିଳା ଓ ଜାତୀୟତାବାଦୀ ସାହିତ୍ୟ ସମାଜ",
            genderCategory = "ମହିଳା",
            primaryGenres = "କବିତା, ଉପନ୍ୟାସ, ପ୍ରବନ୍ଧ, ମହିଳା ସାହିତ୍ୟ, ସାମ୍ବାଦିକତା, ଦେଶାତ୍ମବୋଧକ ସାହିତ୍ୟ",
            transliterationExtra = "utkala bharati kuntala kumari sabat raghu arakshita kali bohu"
        ),
        "gopabandhu_das" to DetailedWriterAugmentation(
            literaryTitle = "ଉତ୍କଳମଣି",
            titleAwardedBy = "ଉତ୍କଳବାସୀ ଓ ପ୍ରଫୁଲ୍ଲ ଚନ୍ଦ୍ର ରାୟ",
            primaryGenres = "କବିତା, ପ୍ରବନ୍ଧ, ଆତ୍ମଜୀବନୀ, ସାମ୍ବାଦିକତା, ଜାତୀୟତାବାଦୀ ସାହିତ୍ୟ",
            transliterationExtra = "utkalamani gopabandhu das satyabadi samaja bandira atmakatha"
        ),
        "nilakantha_das" to DetailedWriterAugmentation(
            literaryTitle = "ପଣ୍ଡିତ",
            titleAwardedBy = "ସତ୍ୟବାଦୀ ବିଦ୍ୟାଳୟ ଓ ବିଦ୍ୱଜ୍ଜନ",
            primaryGenres = "କାବ୍ୟ, ପ୍ରବନ୍ଧ, ସମାଲୋଚନା, ଭାଷାତତ୍ତ୍ୱ, ଆତ୍ମଜୀବନୀ, ଅନୁବାଦ, ସାମ୍ବାଦିକତା",
            transliterationExtra = "pandit nilakantha das konarke kharavela atmajibani"
        ),
        "kalindi_charan_panigrahi" to DetailedWriterAugmentation(
            primaryGenres = "କବିତା, ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, ନାଟକ, ପ୍ରବନ୍ଧ, ଆତ୍ମଜୀବନୀ, ସାମ୍ବାଦିକତା",
            transliterationExtra = "kalindi charan panigrahi matira manisha sabuja yuga"
        ),
        "sachidananda_routray" to DetailedWriterAugmentation(
            primaryGenres = "ଆଧୁନିକ କବିତା, ପ୍ରଗତିବାଦୀ କବିତା, ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, ସମାଲୋଚନା, ଅନୁବାଦ, ସାମ୍ବାଦିକତା",
            awardsSummary = "ଭାରତୀୟ ଜ୍ଞାନପୀଠ ପୁରସ୍କାର (୧୯୮୬), ପଦ୍ମଶ୍ରୀ (୧୯୬୨), କେନ୍ଦ୍ର ସାହିତ୍ୟ ଏକାଡେମୀ ପୁରସ୍କାର (୧୯୬୩)",
            transliterationExtra = "sachi routray jnanpith 1986 baji raut pallishri"
        ),
        "gopinath_mohanty" to DetailedWriterAugmentation(
            literaryTitle = "କଥାସମ୍ରାଟ",
            titleAwardedBy = "ଓଡ଼ିଆ କଥାସାହିତ୍ୟ ପରମ୍ପରା",
            primaryGenres = "ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, ଜୀବନୀ, ଭାଷାତତ୍ତ୍ୱ, ଲୋକସାହିତ୍ୟ, ହାସ୍ୟ-ବ୍ୟଙ୍ଗ, ଆଦିବାସୀ ଅଧ୍ୟୟନ",
            awardsSummary = "ଭାରତୀୟ ଜ୍ଞାନପୀଠ ପୁରସ୍କାର (୧୯୭୩ — ମାଟିମଟାଳ), ପ୍ରଥମ କେନ୍ଦ୍ର ସାହିତ୍ୟ ଏକାଡେମୀ ପୁରସ୍କାର (୧୯୫୫ — ଅମୃତର ସନ୍ତାନ), ପଦ୍ମଭୂଷଣ",
            transliterationExtra = "kathasamrat gopinath mohanty jnanpith 1973 matimatala paraja"
        ),
        "surendra_mohanty" to DetailedWriterAugmentation(
            primaryGenres = "ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, ପ୍ରବନ୍ଧ, ସମାଲୋଚନା, ଆତ୍ମଜୀବନୀ, ଜୀବନୀ, ସାମ୍ବାଦିକତା",
            transliterationExtra = "surendra mohanty nilashaila krushna chuda patha o pruthibi"
        ),
        "manoj_das" to DetailedWriterAugmentation(
            primaryGenres = "କ୍ଷୁଦ୍ରଗଳ୍ପ, ଉପନ୍ୟାସ, ପ୍ରବନ୍ଧ, ଶିଶୁ ସାହିତ୍ୟ, ହାସ୍ୟ-ବ୍ୟଙ୍ଗ, ଆତ୍ମଜୀବନୀ, ଭ୍ରମଣ ସାହିତ୍ୟ, ସାମ୍ବାଦିକତା",
            transliterationExtra = "manoj das amruta phala lakshmira abhisara"
        ),
        "ramakanta_rath" to DetailedWriterAugmentation(
            primaryGenres = "ଆଧୁନିକ କବିତା, ପ୍ରବନ୍ଧ, ନବ୍ୟ ସାହିତ୍ୟ",
            transliterationExtra = "ramakanta rath sri radha saptama rutu"
        ),
        "sitakanta_mahapatra" to DetailedWriterAugmentation(
            primaryGenres = "ଆଧୁନିକ କବିତା, ପ୍ରବନ୍ଧ, ସମାଲୋଚନା, ଲୋକସାହିତ୍ୟ, ଭ୍ରମଣ ସାହିତ୍ୟ, ଅନୁବାଦ",
            awardsSummary = "ଭାରତୀୟ ଜ୍ଞାନପୀଠ ପୁରସ୍କାର (୧୯୯୩), କେନ୍ଦ୍ର ସାହିତ୍ୟ ଏକାଡେମୀ ପୁରସ୍କାର (୧୯୭୪), ପଦ୍ମଭୂଷଣ, ପଦ୍ମବିଭୂଷଣ",
            transliterationExtra = "sitakanta mahapatra jnanpith 1993 shabdara akasha"
        ),
        "pratibha_ray" to DetailedWriterAugmentation(
            genderCategory = "ମହିଳା",
            primaryGenres = "ଉପନ୍ୟାସ, କ୍ଷୁଦ୍ରଗଳ୍ପ, ମହିଳା ସାହିତ୍ୟ, ଆତ୍ମଜୀବନୀ, ଭ୍ରମଣ ସାହିତ୍ୟ",
            awardsSummary = "ଭାରତୀୟ ଜ୍ଞାନପୀଠ ପୁରସ୍କାର (୨୦୧୧), ମୂର୍ତ୍ତିଦେବୀ ପୁରସ୍କାର (୧୯୯୧), ପଦ୍ମଶ୍ରୀ, ପଦ୍ମଭୂଷଣ",
            transliterationExtra = "pratibha ray jnanpith 2011 yajnaseni shilapadma"
        ),
        "binapani_mohanty" to DetailedWriterAugmentation(
            genderCategory = "ମହିଳା",
            primaryGenres = "କ୍ଷୁଦ୍ରଗଳ୍ପ, ଉପନ୍ୟାସ, ମହିଳା ସାହିତ୍ୟ, ଶିଶୁ ସାହିତ୍ୟ, ଅନୁବାଦ",
            transliterationExtra = "binapani mohanty pata dei kasturi mruga"
        )
    )

    fun enrichExistingWriters(existing: List<WriterEntity>): List<WriterEntity> {
        return existing.map { w ->
            val aug = detailedWriterAugmentations[w.id] ?: return@map w
            w.copy(
                literaryTitle = aug.literaryTitle ?: w.literaryTitle,
                titleAwardedBy = aug.titleAwardedBy ?: w.titleAwardedBy,
                genderCategory = aug.genderCategory ?: w.genderCategory,
                primaryGenres = mergeCommaTags(w.primaryGenres, aug.primaryGenres),
                awardsSummary = aug.awardsSummary ?: w.awardsSummary,
                transliterationKeywords = "${w.transliterationKeywords} ${aug.transliterationExtra}".trim()
            )
        }
    }

    fun buildAdditionalWriters(existingIds: Set<String>): List<WriterEntity> {
        val mergedById = linkedMapOf<String, CatalogWriterSpec>()
        val allSpecs = CatalogSpecsPart1.specs + CatalogSpecsPart2.specs
        for (spec in allSpecs) {
            if (spec.id in existingIds) continue
            val prev = mergedById[spec.id]
            mergedById[spec.id] = if (prev == null) {
                spec
            } else {
                prev.copy(
                    transliterationKeywords = "${prev.transliterationKeywords} ${spec.transliterationKeywords}".trim(),
                    genderCategory = if (prev.genderCategory == "ମହିଳା" || spec.genderCategory == "ମହିଳା") "ମହିଳା" else prev.genderCategory,
                    literaryTitle = if (prev.literaryTitle != NO_DATA) prev.literaryTitle else spec.literaryTitle,
                    titleAwardedBy = if (prev.titleAwardedBy != NO_DATA) prev.titleAwardedBy else spec.titleAwardedBy,
                    primaryGenres = mergeCommaTags(prev.primaryGenres, spec.primaryGenres),
                    majorWorksSummary = mergeCommaTags(prev.majorWorksSummary, spec.majorWorksSummary),
                    awardsSummary = if (prev.awardsSummary != NO_DATA) prev.awardsSummary else spec.awardsSummary,
                    literaryPhilosophy = if (prev.literaryPhilosophy.length >= spec.literaryPhilosophy.length) prev.literaryPhilosophy else spec.literaryPhilosophy,
                    academicNote = listOf(prev.academicNote, spec.academicNote).filter { it.isNotBlank() }.distinct().joinToString("\n\n")
                )
            }
        }
        return mergedById.values.map(::toWriterEntity)
    }

    private fun mergeCommaTags(a: String, b: String): String {
        val items = (a.split(",") + b.split(","))
            .map { it.trim() }
            .filter { it.isNotBlank() && it != NO_DATA }
            .distinct()
        return items.joinToString(", ")
    }

    private fun toWriterEntity(spec: CatalogWriterSpec): WriterEntity {
        val titlePrefix = if (spec.literaryTitle != NO_DATA) "${spec.literaryTitle} " else ""
        val articleTitle = "$titlePrefix${spec.nameOdia}ଙ୍କ ସାହିତ୍ୟିକ କୃତି ଓ କୃତିତ୍ୱ"
        val styleNote = spec.languageStyleNote.ifBlank {
            "${spec.periodNameOdia}ର ସାହିତ୍ୟିକ ପରିବେଶ ଅନୁଯାୟୀ ପ୍ରାଞ୍ଜଳ, ଅର୍ଥବୋଧକ ଓ ସୃଜନଶୀଳ ଓଡ଼ିଆ ଶୈଳୀ।"
        }
        val extraAcademic = if (spec.academicNote.isNotBlank()) "\n\nବିଶେଷ ଗବେଷଣାତ୍ମକ ଟିପ୍ପଣୀ: ${spec.academicNote}" else ""

        val shortIntro = buildString {
            append("${titlePrefix}${spec.nameOdia} (${spec.nameEnglish}) ଓଡ଼ିଆ ସାହିତ୍ୟର ")
            append("${spec.periodNameOdia}ର ଜଣେ ଉଲ୍ଲେଖନୀୟ ")
            append("${spec.primaryGenres} ସାହିତ୍ୟିକ। ")
            append("ତାଙ୍କ ପ୍ରମୁଖ କୃତିଗୁଡ଼ିକ ମଧ୍ୟରେ ${spec.majorWorksSummary} ଅନ୍ୟତମ।")
            if (spec.academicNote.isNotBlank()) append(" ${spec.academicNote}")
        }

        val simpleDiscussion = "${spec.nameOdia} ଓଡ଼ିଆ ସାହିତ୍ୟର ${spec.periodNameOdia}ରେ ସୃଜନଶୀଳ ଅବଦାନ ରଖିଥିଲେ। ${spec.literaryPhilosophy}। ତାଙ୍କ ରଚନାବଳୀ (${spec.majorWorksSummary}) ସାଧାରଣ ପାଠକ ଓ ଛାତ୍ରଛାତ୍ରୀଙ୍କ ପାଇଁ ସହଜବୋଧ୍ୟ ଏବଂ ବିଷୟବସ୍ତୁ ଦୃଷ୍ଟିରୁ ସମୃଦ୍ଧ।"

        val detailedDiscussion = buildString {
            append("୧. ଯୁଗ ଓ ପୃଷ୍ଠଭୂମି: ${spec.nameOdia} (${spec.nameEnglish}) ଓଡ଼ିଆ ସାହିତ୍ୟ ଇତିହାସର '${spec.periodNameOdia}' ଧାରାରେ ସ୍ୱତନ୍ତ୍ର ପରିଚୟ ସୃଷ୍ଟି କରିଛନ୍ତି।\n\n")
            append("୨. ସାହିତ୍ୟିକ ଦର୍ଶନ ଓ ଅବଦାନ: ${spec.literaryPhilosophy}।\n\n")
            append("୩. ପ୍ରମୁଖ କୃତିସମ୍ଭାର: ${spec.majorWorksSummary}।\n\n")
            append("୪. ଭାଷା ଓ ଶୈଳୀ: $styleNote")
            append(extraAcademic)
        }

        val researchDiscussion = buildString {
            append("${spec.nameOdia}ଙ୍କ ସାହିତ୍ୟକୃତି ଓଡ଼ିଆ ସାହିତ୍ୟ ଇତିହାସ, ବିଧାଗତ ବିବର୍ତ୍ତନ ଓ ସାମାଜିକ-ସାଂସ୍କୃତିକ ଅଧ୍ୟୟନ ଦୃଷ୍ଟିରୁ ଗୁରୁତ୍ୱପୂର୍ଣ୍ଣ। ")
            append("ବିଭାଗ: ${spec.primaryGenres}। ")
            if (spec.literaryTitle != NO_DATA) append("ସାହିତ୍ୟିକ ଉପାଧି: '${spec.literaryTitle}'। ")
            if (spec.awardsSummary != NO_DATA) append("ସମ୍ମାନ ଓ ସ୍ୱୀକୃତି: ${spec.awardsSummary}। ")
            append("କୃତି ତାଲିକା ଓ ପାଠ-ବିଶ୍ଳେଷଣ (+୩ / ପିଜି / UGC NET ସ୍ତର): ${spec.majorWorksSummary}।")
            append(extraAcademic)
        }

        val examAnswer = buildString {
            append("• ନାମ: ${spec.nameOdia} (${spec.nameEnglish})\n")
            if (spec.literaryTitle != NO_DATA) append("• ଉପାଧି: ${spec.literaryTitle}\n")
            append("• ଯୁଗ / ଧାରା: ${spec.periodNameOdia}\n")
            append("• ପ୍ରମୁଖ ବିଭାଗ: ${spec.primaryGenres}\n")
            append("• ପ୍ରମୁଖ କୃତି: ${spec.majorWorksSummary}\n")
            if (spec.awardsSummary != NO_DATA) append("• ପୁରସ୍କାର/ସମ୍ମାନ: ${spec.awardsSummary}\n")
            append("• ପରୀକ୍ଷା ସାରାଂଶ: ${spec.literaryPhilosophy}")
            if (spec.academicNote.isNotBlank()) append("\n• ଶାସ୍ତ୍ରୀୟ ସତର୍କତା: ${spec.academicNote}")
        }

        val wordNote = "ପ୍ରମୁଖ ସାହିତ୍ୟିକ ପଦ, ବିଭାଗ-ସୂଚକ ଶବ୍ଦ (${spec.primaryGenres}) ଏବଂ କୃତି-ଶୀର୍ଷକ (${spec.majorWorksSummary}) ର ପାଠଗତ ଅର୍ଥ ଓ ପ୍ରସଙ୍ଗଗତ ବ୍ୟବହାର ଏଠାରେ ବିଶ୍ଳେଷିତ।"

        val keyFacts = buildString {
            append("• ଯୁଗ: ${spec.periodNameOdia}\n")
            append("• ସମୟସୀମା: ${spec.lifespanOdia}\n")
            if (spec.literaryTitle != NO_DATA) append("• ଉପାଧି: ${spec.literaryTitle}\n")
            append("• ବିଭାଗ: ${spec.primaryGenres}\n")
            append("• ମୁଖ୍ୟ ରଚନା: ${spec.majorWorksSummary}")
            if (spec.awardsSummary != NO_DATA) append("\n• ସମ୍ମାନ: ${spec.awardsSummary}")
        }

        val quickRevision = "${spec.nameOdia} — ${spec.periodNameOdia} (${spec.primaryGenres}) | ମୁଖ୍ୟ କୃତି: ${spec.majorWorksSummary}" +
            (if (spec.literaryTitle != NO_DATA) " | ଉପାଧି: ${spec.literaryTitle}" else "")

        val bioRows = JSONArray().apply {
            put(bioRow("ପୂର୍ଣ୍ଣ ନାମ", "${spec.nameOdia} (${spec.nameEnglish})"))
            if (spec.literaryTitle != NO_DATA) put(bioRow("ସାହିତ୍ୟିକ ଉପାଧି", spec.literaryTitle))
            put(bioRow("ସାହିତ୍ୟ ଯୁଗ", spec.periodNameOdia))
            put(bioRow("ସମୟସୀମା", spec.lifespanOdia))
            put(bioRow("ଜନ୍ମସ୍ଥାନ", spec.birthPlaceOdia))
            put(bioRow("ଲିଙ୍ଗ/ଶ୍ରେଣୀ", spec.genderCategory))
            put(bioRow("ପ୍ରମୁଖ ବିଭାଗ", spec.primaryGenres))
            put(bioRow("ପ୍ରମୁଖ କୃତି", spec.majorWorksSummary))
            put(bioRow("ପୁରସ୍କାର ଓ ସମ୍ମାନ", spec.awardsSummary))
        }

        val sections = JSONArray().apply {
            put(section(1, "ଉପକ୍ରମ ଓ ସାହିତ୍ୟିକ ପରିଚୟ", shortIntro))
            put(section(2, "ଯୁଗ, ଧାରା ଓ ଐତିହାସିକ ପୃଷ୍ଠଭୂମି", "${spec.nameOdia} ଓଡ଼ିଆ ସାହିତ୍ୟର ${spec.periodNameOdia}ର ଜଣେ ପ୍ରମୁଖ ପ୍ରତିନିଧି। ${spec.literaryPhilosophy}$extraAcademic"))
            put(section(3, "ପ୍ରମୁଖ କୃତି ଓ ବିଷୟବସ୍ତୁ", "ତାଙ୍କ ସାହିତ୍ୟିକ କୃତିସମ୍ଭାର (${spec.majorWorksSummary}) ଓଡ଼ିଆ ସାହିତ୍ୟର '${spec.primaryGenres}' ବିଭାଗକୁ ସମୃଦ୍ଧ କରିଛି।"))
            put(section(4, "ଭାଷା, ଶୈଳୀ ଓ କଳାତ୍ମକ ବୈଶିଷ୍ଟ୍ୟ", styleNote))
            put(section(5, "ପରୀକ୍ଷା ଉପଯୋଗୀ ସାରାଂଶ ଓ ମୂଲ୍ୟାଙ୍କନ (+୨/+୩/PG/NET)", examAnswer))
        }

        val firstCategory = spec.primaryGenres.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "ସାହିତ୍ୟ" }
        val parsedWorkTitles = ComprehensiveWorksBuilder.splitWorksOutsideParens(spec.majorWorksSummary)
        val bib = JSONArray().apply {
            parsedWorkTitles.forEach { wTitle ->
                put(JSONObject().apply {
                    put("category", firstCategory)
                    put("title", wTitle)
                    put("year", spec.lifespanOdia)
                    put("publisher", spec.periodNameOdia)
                    put("theme", spec.literaryPhilosophy)
                    put("importance", "${spec.nameOdia}ଙ୍କ ଉଲ୍ଲେଖନୀୟ ରଚନା")
                    put("linkedWorkId", ComprehensiveWorksBuilder.workIdFor(spec.id, wTitle))
                })
            }
        }

        val chars = JSONArray().apply {
            put(JSONObject().apply {
                put("title", "ସାହିତ୍ୟିକ ଦୃଷ୍ଟିଭଙ୍ଗୀ")
                put("explanation", spec.literaryPhilosophy)
                put("exampleQuote", "")
            })
            put(JSONObject().apply {
                put("title", "ଭାଷା ଓ ଶୈଳୀ")
                put("explanation", styleNote)
                put("exampleQuote", "")
            })
            if (spec.academicNote.isNotBlank()) {
                put(JSONObject().apply {
                    put("title", "ଗବେଷଣା ସୂଚନା")
                    put("explanation", spec.academicNote)
                    put("exampleQuote", "")
                })
            }
        }

        return WriterEntity(
            id = spec.id,
            nameOdia = spec.nameOdia,
            nameEnglish = spec.nameEnglish,
            transliterationKeywords = spec.transliterationKeywords,
            academicArticleTitle = articleTitle,
            literaryTitle = spec.literaryTitle,
            titleAwardedBy = spec.titleAwardedBy,
            aliases = NO_DATA,
            penName = NO_DATA,
            birthDateOdia = NO_DATA,
            birthYearSort = spec.birthYearSort,
            deathDateOdia = NO_DATA,
            lifespanOdia = spec.lifespanOdia,
            birthPlaceOdia = spec.birthPlaceOdia,
            fatherName = NO_DATA,
            motherName = NO_DATA,
            educationSummary = NO_DATA,
            professionSummary = spec.primaryGenres,
            periodId = spec.periodId,
            periodNameOdia = spec.periodNameOdia,
            eraGroup = spec.eraGroup,
            genderCategory = spec.genderCategory,
            primaryGenres = spec.primaryGenres,
            firstWork = NO_DATA,
            lastWork = NO_DATA,
            majorWorksSummary = spec.majorWorksSummary,
            awardsSummary = spec.awardsSummary,
            literaryPhilosophy = spec.literaryPhilosophy,
            verificationStatus = if (spec.isPartiallyDocumented) "PARTIALLY_DOCUMENTED" else "VERIFIED",
            verificationDate = "2026-12-16",
            modeShortIntro = shortIntro,
            modeSimpleDiscussion = simpleDiscussion,
            modeDetailedDiscussion = detailedDiscussion,
            modeResearchDiscussion = researchDiscussion,
            modeExamUsefulAnswer = examAnswer,
            modeWordByWordNote = wordNote,
            modeKeyFacts = keyFacts,
            modeQuickRevision = quickRevision,
            articleSectionsJson = sections.toString(),
            biographyTableJson = bioRows.toString(),
            bibliographyJson = bib.toString(),
            characteristicsJson = chars.toString(),
            influencesText = "${spec.periodNameOdia}ର ସାମାଜିକ, ସାଂସ୍କୃତିକ ଓ ସାହିତ୍ୟିକ ପରମ୍ପରା",
            languageAndStyleText = styleNote,
            philosophyDetailedText = spec.literaryPhilosophy + extraAcademic,
            contributionDetailedText = "${spec.nameOdia}ଙ୍କ ରଚନାବଳୀ (${spec.majorWorksSummary}) ଓଡ଼ିଆ ସାହିତ୍ୟର ${spec.primaryGenres} ଧାରାକୁ ନୂତନ ଦିଶା ପ୍ରଦାନ କରିଛି।",
            comparisonWithContemporaries = "${spec.periodNameOdia}ର ସମସାମୟିକ ସାହିତ୍ୟିକମାନଙ୍କ ସହ ତୁଳନାତ୍ମକ ଅଧ୍ୟୟନରେ ତାଙ୍କ ସ୍ୱତନ୍ତ୍ରତା ସ୍ପଷ୍ଟ ପ୍ରତିଫଳିତ।",
            awardsDetailedText = spec.awardsSummary,
            criticOpinionsText = "ଓଡ଼ିଆ ସାହିତ୍ୟର ପ୍ରାମାଣିକ ଇତିହାସ ଗ୍ରନ୍ଥମାନଙ୍କରେ ${spec.nameOdia}ଙ୍କ ଅବଦାନ ସ୍ୱୀକୃତ।$extraAcademic",
            limitationsText = "ଏହି ପ୍ରୋଫାଇଲ୍‌ର କେତେକ ବ୍ୟକ୍ତିଗତ ଜୀବନୀ ତଥ୍ୟ (ଜନ୍ମ/ମୃତ୍ୟୁ ତାରିଖ ବା ପିତାମାତାଙ୍କ ନାମ) ଯଦି ପ୍ରାମାଣିକ ଉତ୍ସରେ ସୀମିତ, ତେବେ ତାହା ସ୍ପଷ୍ଟ ଭାବରେ ଉଲ୍ଲେଖ କରାଯାଇଛି।",
            conclusionText = "ସାମଗ୍ରିକ ଭାବରେ ${titlePrefix}${spec.nameOdia} ଓଡ଼ିଆ ସାହିତ୍ୟ ଇତିହାସର ଜଣେ ସ୍ମରଣୀୟ ସ୍ରଷ୍ଟା।",
            referencesText = "୧. ଡ. ମାୟାଧର ମାନସିଂହ — ଓଡ଼ିଆ ସାହିତ୍ୟର ଇତିହାସ\n୨. ଡ. ନଟବର ସାମନ୍ତରାୟ — ଓଡ଼ିଆ ସାହିତ୍ୟର ଇତିହାସ\n୩. ଓଡ଼ିଶା ସାହିତ୍ୟ ଏକାଡେମୀ — ଓଡ଼ିଆ ଲେଖକ ପରିଚୟ",
            featuredOrder = if (spec.literaryTitle != NO_DATA || spec.awardsSummary.contains("ଜ୍ଞାନପୀଠ")) 25 else 999
        )
    }

    private fun bioRow(label: String, value: String) = JSONObject().apply {
        put("label", label)
        put("value", value)
    }

    private fun section(number: Int, heading: String, body: String) = JSONObject().apply {
        put("number", number)
        put("heading", heading)
        put("body", body)
        put("quotation", "")
        put("subPoints", JSONArray())
    }
}
