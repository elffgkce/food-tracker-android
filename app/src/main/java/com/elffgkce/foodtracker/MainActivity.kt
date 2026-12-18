package com.elffgkce.foodtracker

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.elffgkce.foodtracker.databinding.ActivityMainBinding
import com.elffgkce.foodtracker.ui.AddFragment
import com.elffgkce.foodtracker.ui.ProfileFragment
import com.elffgkce.foodtracker.ui.ReportFragment
import com.elffgkce.foodtracker.ui.TodayFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            view.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = if (imeVisible) imeBottom else 0
            )
            binding.bottomNav.isVisible = !imeVisible
            insets
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_add -> AddFragment()
                R.id.nav_report -> ReportFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> TodayFragment()
            }
            showFragment(fragment)
            true
        }

        binding.bottomNav.setOnItemReselectedListener { }

        if (savedInstanceState == null) {
            showFragment(TodayFragment())
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}