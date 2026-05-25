package com.maintrak.app.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.maintrak.app.R
import com.maintrak.app.databinding.ActivityMainBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val hideBottomNav = destination.id in listOf(R.id.loginFragment)
            binding.bottomNav.visibility = if (hideBottomNav)
                android.view.View.GONE else android.view.View.VISIBLE
        }

        handleDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "maintrak") return
        when (uri.host) {
            "eq" -> {
                val equipmentId = uri.lastPathSegment ?: return
                val bundle = Bundle().apply { putString("equipmentId", equipmentId) }
                navController.navigate(R.id.equipmentDetailFragment, bundle)
            }
            "room" -> {
                val roomNumber = uri.lastPathSegment ?: return
                val bundle = Bundle().apply { putString("roomNumber", roomNumber) }
                navController.navigate(R.id.roomDetailFragment, bundle)
            }
            "scan" -> navController.navigate(R.id.qrScannerFragment)
        }
    }
}
