package com.subrat.odiasahityayuga.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentSettingsBinding
import com.subrat.odiasahityayuga.data.local.AppThemeMode
import com.subrat.odiasahityayuga.data.local.ReaderFontFamily
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()

    private val createBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                val json = vm.repository.exportUserDataBackupJson()
                requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(requireContext(), "ବ୍ୟାକ୍‌ଅପ୍ JSON ସଫଳତାର ସହ ସାଇତା ହେଲା!", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(requireContext(), "ବ୍ୟାକ୍‌ଅପ୍ ସାଇତିବାରେ ତ୍ରୁଟି ହେଲା।", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.chipFontSystem.text = "Inter (Bilingual)"

        binding.chipThemeLight.setOnClickListener { vm.setThemeMode(AppThemeMode.LIGHT) }
        binding.chipThemeSepia.setOnClickListener { vm.setThemeMode(AppThemeMode.SEPIA) }
        binding.chipThemeDark.setOnClickListener { vm.setThemeMode(AppThemeMode.DARK) }
        binding.chipThemeAmoled.setOnClickListener { vm.setThemeMode(AppThemeMode.AMOLED) }

        binding.chipFontSans.setOnClickListener { vm.setFontFamily(ReaderFontFamily.NOTO_SANS_ORIYA) }
        binding.chipFontSerif.setOnClickListener { vm.setFontFamily(ReaderFontFamily.NOTO_SERIF_ORIYA) }
        binding.chipFontSystem.setOnClickListener { vm.setFontFamily(ReaderFontFamily.INTER) }

        binding.sliderFontSize.addOnChangeListener { _, value, fromUser ->
            binding.tvFontSizeValue.text = "ଅକ୍ଷର ଆକାର: ${value.toInt()} sp"
            if (fromUser) vm.setFontSize(value)
        }
        binding.sliderLineSpacing.addOnChangeListener { _, value, fromUser ->
            binding.tvLineSpacingValue.text = String.format(Locale.getDefault(), "ଧାଡ଼ି ବ୍ୟବଧାନ: %.2fx", value)
            if (fromUser) vm.setLineSpacing(value)
        }
        binding.switchBilingual.setOnCheckedChangeListener { _, isChecked ->
            vm.setShowEnglishSubtitles(isChecked)
        }

        binding.btnExportUserBackup.setOnClickListener {
            createBackupLauncher.launch("odia_sahitya_yuga_backup.json")
        }
        binding.btnOpenDownloads.setOnClickListener {
            findNavController().navigate(R.id.downloadsContentFragment)
        }
        binding.btnOpenSources.setOnClickListener {
            findNavController().navigate(R.id.sourcesReferencesFragment)
        }
        binding.btnOpenAbout.setOnClickListener {
            findNavController().navigate(R.id.aboutFragment)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.readerSettings.collect { s ->
                    when (s.themeMode) {
                        AppThemeMode.LIGHT -> binding.chipThemeLight.isChecked = true
                        AppThemeMode.SEPIA -> binding.chipThemeSepia.isChecked = true
                        AppThemeMode.DARK -> binding.chipThemeDark.isChecked = true
                        AppThemeMode.AMOLED -> binding.chipThemeAmoled.isChecked = true
                    }
                    when (s.fontFamily) {
                        ReaderFontFamily.NOTO_SANS_ORIYA -> binding.chipFontSans.isChecked = true
                        ReaderFontFamily.NOTO_SERIF_ORIYA -> binding.chipFontSerif.isChecked = true
                        ReaderFontFamily.INTER -> binding.chipFontSystem.isChecked = true
                    }
                    binding.sliderFontSize.value = s.fontSizeSp.coerceIn(12f, 36f)
                    binding.tvFontSizeValue.text = "ଅକ୍ଷର ଆକାର: ${s.fontSizeSp.toInt()} sp"
                    val ls = s.lineSpacingMultiplier.coerceIn(1.15f, 2.0f)
                    val snappedLs = (Math.round(ls * 20f) / 20f).coerceIn(1.15f, 2.0f)
                    binding.sliderLineSpacing.value = snappedLs
                    binding.tvLineSpacingValue.text = String.format(Locale.getDefault(), "ଧାଡ଼ି ବ୍ୟବଧାନ: %.2fx", snappedLs)
                    binding.switchBilingual.isChecked = s.showEnglishSubtitles
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
