package com.dapurpintar.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import com.dapurpintar.app.ui.categories.CategoryFragment
import com.dapurpintar.app.ui.favorites.FavoriteFragment
import com.dapurpintar.app.ui.home.HomeFragment
import com.dapurpintar.app.ui.profile.ProfileFragment
import com.dapurpintar.app.ui.search.SearchFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private val fragmentTags = mapOf(
        R.id.nav_home to "fragment_home",
        R.id.nav_categories to "fragment_categories",
        R.id.nav_search to "fragment_search",
        R.id.nav_favorites to "fragment_favorites",
        R.id.nav_profile to "fragment_profile"
    )

    private val fragmentCache = mutableMapOf<Int, Fragment>()
    private var currentFragment: Fragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navigation = findViewById<BottomNavigationView>(
            R.id.bottomNavigation
        )

        // Pulihkan Fragment yang sudah ada setelah Activity dibuat ulang.
        fragmentTags.forEach { (itemId, tag) ->
            supportFragmentManager.findFragmentByTag(tag)?.let {
                fragmentCache[itemId] = it
            }
        }

        currentFragment = fragmentCache.values.firstOrNull {
            it.isVisible
        }

        navigation.setOnItemSelectedListener { item ->
            showFragment(item.itemId)
            true
        }

        if (savedInstanceState == null) {
            navigation.selectedItemId = R.id.nav_home
        } else {
            val selectedId = fragmentTags.entries.firstOrNull {
                fragmentCache[it.key]?.isVisible == true
            }?.key ?: R.id.nav_home

            navigation.selectedItemId = selectedId

            if (currentFragment == null) {
                showFragment(selectedId)
            }
        }
    }

    private fun createFragment(itemId: Int): Fragment? {
        return when (itemId) {
            R.id.nav_home -> HomeFragment()
            R.id.nav_categories -> CategoryFragment()
            R.id.nav_search -> SearchFragment()
            R.id.nav_favorites -> FavoriteFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> null
        }
    }

    private fun showFragment(itemId: Int) {
        val tag = fragmentTags[itemId] ?: return

        val fragment = fragmentCache[itemId]
            ?: createFragment(itemId)?.also {
                fragmentCache[itemId] = it
            }
            ?: return

        if (currentFragment === fragment) return

        val transaction = supportFragmentManager.beginTransaction()

        currentFragment?.let {
            transaction.hide(it)
            transaction.setMaxLifecycle(
                it,
                Lifecycle.State.CREATED
            )
        }

        if (fragment.isAdded) {
            transaction.show(fragment)
        } else {
            transaction.add(
                R.id.fragmentContainer,
                fragment,
                tag
            )
        }

        transaction.setMaxLifecycle(
            fragment,
            Lifecycle.State.RESUMED
        )

        transaction.commit()
        currentFragment = fragment
    }

    fun openRecipe(id: String) {
        startActivity(
            Intent(this, RecipeDetailActivity::class.java)
                .putExtra("recipe_id", id)
        )
    }
}
