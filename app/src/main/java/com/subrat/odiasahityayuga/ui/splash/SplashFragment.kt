package com.subrat.odiasahityayuga.ui.splash

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.R
import com.example.databinding.FragmentSplashBinding
import com.subrat.odiasahityayuga.domain.models.InitStatus
import com.subrat.odiasahityayuga.viewmodels.SahityaMainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val vm: SahityaMainViewModel by activityViewModels()
    private var navigated = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        vm.triggerInitialization()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.initStatus.collect { status ->
                    when (status) {
                        is InitStatus.Loading -> {
                            binding.progressInit.setProgressCompat(status.progressPercent, true)
                            binding.tvSplashStatus.text = status.messageOdia
                        }
                        is InitStatus.Ready -> {
                            binding.progressInit.setProgressCompat(100, true)
                            binding.tvSplashStatus.text = "ଅଫଲାଇନ୍ ଓଡ଼ିଆ ସାହିତ୍ୟ କୋଷ ପ୍ରସ୍ତୁତ!"
                            if (!navigated) {
                                navigated = true
                                delay(300)
                                if (isAdded) {
                                    findNavController().navigate(
                                        R.id.homeFragment,
                                        null,
                                        NavOptions.Builder()
                                            .setPopUpTo(R.id.splashFragment, true)
                                            .build()
                                    )
                                }
                            }
                        }
                        is InitStatus.Error -> {
                            binding.tvSplashStatus.text = status.messageOdia
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
