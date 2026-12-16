package com.subrat.odiasahityayuga.ui.tools

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.databinding.FragmentDownloadsBinding
import com.subrat.odiasahityayuga.adapters.AcademicSectionInflater
import com.subrat.odiasahityayuga.utils.AcademicUtils
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch

class DownloadsContentFragment : Fragment() {

    private var _binding: FragmentDownloadsBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private val openJsonLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            requireContext().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        }.onSuccess { raw ->
            if (!raw.isNullOrBlank()) {
                vm.importOfflinePackage(raw)
            }
        }.onFailure {
            binding.tvImportResultStatus.visibility = View.VISIBLE
            binding.tvImportResultStatus.text = "ଫାଇଲ୍ ପଢ଼ିବାରେ ତ୍ରୁଟି ହେଲା।"
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDownloadsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        vm.refreshInventory()

        binding.btnImportJsonPackage.setOnClickListener {
            openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.inventory.collect { inv ->
                        if (inv != null) {
                            binding.tvInventoryBreakdown.text = buildString {
                                append("• ସାହିତ୍ୟ ଯୁଗ ଓ ଧାରା: ${AcademicUtils.toOdiaDigits(inv.totalPeriods)}\n")
                                append("• ପ୍ରାମାଣିକ ସାହିତ୍ୟିକ ପ୍ରବନ୍ଧ (Verified): ${AcademicUtils.toOdiaDigits(inv.verifiedWriters)}\n")
                                append("• ଆଂଶିକ ପ୍ରାମାଣିକ (Partially Documented): ${AcademicUtils.toOdiaDigits(inv.partiallyDocumentedWriters)}\n")
                                append("• ବିସ୍ତୃତ ସାହିତ୍ୟ କୃତି: ${AcademicUtils.toOdiaDigits(inv.totalWorks)}\n")
                                append("• ପ୍ରଶ୍ନୋତ୍ତର (PYQ + MCQ + Descriptive): ${AcademicUtils.toOdiaDigits(inv.totalQuestions)}\n")
                                append("• ଓଡ଼ିଆ ଅଭିଧାନ ଶବ୍ଦ: ${AcademicUtils.toOdiaDigits(inv.totalDictionaryWords)}\n\n")
                                append(inv.plannedExpansionsNote)
                            }
                        }
                    }
                }
                launch {
                    vm.importResult.collect { res ->
                        if (res != null) {
                            binding.tvImportResultStatus.visibility = View.VISIBLE
                            binding.tvImportResultStatus.text = res.messageOdia
                        }
                    }
                }
                launch {
                    vm.repository.allContentVersions.collect { versions ->
                        binding.installedPackagesContainer.removeAllViews()
                        versions.forEach { v ->
                            AcademicSectionInflater.addSimpleClickableCard(
                                container = binding.installedPackagesContainer,
                                badge = "${v.versionName} • ${v.statusLabel}",
                                title = v.packageTitleOdia,
                                subtitle = "ସଂସ୍ଥାପିତ: ${AcademicUtils.formatTimestamp(v.installedAt)}",
                                body = "ସାହିତ୍ୟିକ: ${AcademicUtils.toOdiaDigits(v.writerCount)} • କୃତି: ${AcademicUtils.toOdiaDigits(v.workCount)} • ଯୁଗ: ${AcademicUtils.toOdiaDigits(v.periodCount)} • ପ୍ରଶ୍ନ: ${AcademicUtils.toOdiaDigits(v.questionCount)}"
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        vm.clearImportStatus()
        super.onDestroyView()
        _binding = null
    }
}
