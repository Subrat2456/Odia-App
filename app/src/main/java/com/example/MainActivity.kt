package com.example

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.databinding.ActivityMainBinding
import com.subrat.odiasahityayuga.OdiaSahityaApp
import com.subrat.odiasahityayuga.data.local.AppThemeMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val topLevelDestinations = setOf(
        R.id.homeFragment,
        R.id.writersListFragment,
        R.id.libraryFragment,
        R.id.examHubFragment,
        R.id.settingsFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyEdgeToEdgeInsets()
        setupNavigation()
        observeThemePreference()
    }

    private var lastBottomInset = 0
    private var bottomBarVisible = false

    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            lastBottomInset = systemBars.bottom
            view.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right
            )
            binding.bottomNavigationView.updatePadding(bottom = systemBars.bottom)
            binding.navHostFragment.updatePadding(bottom = if (bottomBarVisible) 0 else lastBottomInset)
            insets
        }
    }

    private fun setupNavigation() {
        val navHost = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHost.navController
        binding.bottomNavigationView.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            bottomBarVisible = destination.id in topLevelDestinations
            binding.bottomNavigationView.visibility = if (bottomBarVisible) View.VISIBLE else View.GONE
            binding.navHostFragment.updatePadding(bottom = if (bottomBarVisible) 0 else lastBottomInset)
        }
    }

    private fun observeThemePreference() {
        val prefs = (application as OdiaSahityaApp).readerPreferences
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                prefs.settingsFlow
                    .map { it.themeMode }
                    .distinctUntilChanged()
                    .collect { mode ->
                        val targetNightMode = when (mode) {
                            AppThemeMode.DARK, AppThemeMode.AMOLED -> AppCompatDelegate.MODE_NIGHT_YES
                            AppThemeMode.LIGHT, AppThemeMode.SEPIA -> AppCompatDelegate.MODE_NIGHT_NO
                        }
                        if (AppCompatDelegate.getDefaultNightMode() != targetNightMode) {
                            AppCompatDelegate.setDefaultNightMode(targetNightMode)
                        }
                    }
            }
        }
    }
}
