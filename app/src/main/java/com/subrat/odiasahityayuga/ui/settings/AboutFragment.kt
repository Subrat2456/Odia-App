package com.subrat.odiasahityayuga.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentDetailScrollBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater

class AboutFragment : Fragment() {

    private var _binding: FragmentDetailScrollBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDetailScrollBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = getString(R.string.title_about)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.tvDetailBadge.text = "ସଂସ୍କରଣ ୧.୧ • Offline-First Research Reader"
        binding.tvDetailTitle.text = getString(R.string.app_name)
        binding.tvDetailSubtitle.text = "${getString(R.string.app_name_english)} • ନିର୍ମାତା (Developer): Subrat"

        binding.sectionsContainer.removeAllViews()
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "୧. ଆପ୍‌ର ଉଦ୍ଦେଶ୍ୟ ଓ ଦର୍ଶନ",
            "‘ଓଡ଼ିଆ ସାହିତ୍ୟ ଯୁଗ’ (+୨, +୩/ବି.ଏ., ଏମ୍.ଏ./ପି.ଜି., ବି.ଏଡ୍., UGC NET/JRF, SET/SLET, SSB ଓ PhD ଗବେଷକଙ୍କ ପାଇଁ) ଓଡ଼ିଆ ସାହିତ୍ୟର ପ୍ରାଚୀନ ଶିଳାଲେଖ ଓ ଚର୍ଯ୍ୟାପଦଠାରୁ ସମକାଳୀନ ଓ ଡିଜିଟାଲ୍ ଯୁଗ ପର୍ଯ୍ୟନ୍ତ ଏକ ସମ୍ପୂର୍ଣ୍ଣ ଅଫଲାଇନ୍ ଗବେଷଣାଧର୍ମୀ ଡିଜିଟାଲ୍ ପାଠାଗାର।"
        )
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "୨. ଶୈକ୍ଷିକ ପ୍ରାମାଣିକତା ନୀତି (Academic Accuracy Charter)",
            "ଏହି ଆପ୍‌ରେ ପ୍ରତ୍ୟେକ ସାହିତ୍ୟିକ ଓ ସାହିତ୍ୟ କୃତି ପାଇଁ ପୃଥକ୍ ଓ ପ୍ରାମାଣିକ ପ୍ରବନ୍ଧ ପ୍ରସ୍ତୁତ କରାଯାଇଛି। ଯେଉଁ ଜୀବନୀ ବା ଐତିହାସିକ ତଥ୍ୟ ପାଇଁ ପ୍ରାମାଣିକ ସୂତ୍ର ଉପଲବ୍ଧ ନାହିଁ, ସେଠାରେ କୌଣସି କାଳ୍ପନିକ ତଥ୍ୟ ନ ଲେଖି ସ୍ପଷ୍ଟ ଭାବରେ ‘ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ’ ବୋଲି ଦର୍ଶାଯାଇଛି।"
        )
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "୩. କପିରାଇଟ୍ ଓ ସାର୍ବଜନୀନ କ୍ଷେତ୍ର ନୀତି (Copyright & Public Domain Policy)",
            "କେବଳ ସାର୍ବଜନୀନ କ୍ଷେତ୍ରର (Public Domain) ପ୍ରାଚୀନ ଓ ମଧ୍ୟଯୁଗୀୟ ତଥା ଶତାବ୍ଦୀ-ପୂର୍ବ ମୂଳ କୃତିଗୁଡ଼ିକର ନିର୍ବାଚିତ ଅଂଶ ମୂଳପାଠ ଓ ପଦ-ଅନ୍ୱୟ ଶିକ୍ଷଣ ପାଇଁ ପ୍ରଦର୍ଶିତ ହୋଇଛି। ସମକାଳୀନ ଓ କପିରାଇଟ୍ ସୁରକ୍ଷିତ ଗ୍ରନ୍ଥଗୁଡ଼ିକର ପୂର୍ଣ୍ଣ ପାଠ ନ ଦେଇ କେବଳ ମୌଳିକ ଶୈକ୍ଷିକ ସାରାଂଶ, ସମାଲୋଚନା ଓ ପରୀକ୍ଷା-ଉପଯୋଗୀ ବିଶ୍ଳେଷଣ ପ୍ରଦାନ କରାଯାଇଛି।"
        )
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "୪. ଗୋପନୀୟତା ନୀତି (Offline-First Privacy Policy)",
            "ଏହି ଆପ୍ ସମ୍ପୂର୍ଣ୍ଣ ଅଫଲାଇନ୍ ଭାବରେ କାର୍ଯ୍ୟ କରେ। ଏଥିରେ କୌଣସି ଲଗ୍‌ଇନ୍, ବିଜ୍ଞାପନ, ଟ୍ରାକର୍ ବା ବ୍ୟକ୍ତିଗତ ତଥ୍ୟ ସଂଗ୍ରହ ନାହିଁ। ଆପଣଙ୍କର ସମସ୍ତ ନୋଟ୍, ବୁକ୍‌ମାର୍କ, ହାଇଲାଇଟ୍, ପଠନ ଇତିହାସ ଓ ପରୀକ୍ଷା ଫଳାଫଳ କେବଳ ଆପଣଙ୍କ ଡିଭାଇସ୍‌ର ସ୍ଥାନୀୟ Room SQLite ତଥ୍ୟଭଣ୍ଡାରରେ ସୁରକ୍ଷିତ ରହେ।"
        )
        AcademicSectionInflater.addSectionBlock(
            binding.sectionsContainer,
            "୫. ମୁକ୍ତ ଉତ୍ସ ଓ ଫଣ୍ଟ ସ୍ୱୀକୃତି (Open-Source Notices)",
            "• ଫଣ୍ଟ: Noto Sans Oriya, Noto Serif Oriya, Inter (SIL Open Font License 1.1)\n• ପ୍ରଯୁକ୍ତିବିଦ୍ୟା: Kotlin, Android Jetpack (Room, Navigation Component, DataStore, ViewBinding), Material Components for Android (Apache License 2.0)।"
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
