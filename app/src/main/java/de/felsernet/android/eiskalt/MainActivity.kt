package de.felsernet.android.eiskalt

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import com.google.android.material.snackbar.Snackbar
import de.felsernet.android.eiskalt.base.PendingWrites
import de.felsernet.android.eiskalt.base.PendingWritesDialogFragment
import de.felsernet.android.eiskalt.common.AuthManager
import de.felsernet.android.eiskalt.common.NetworkMonitor
import de.felsernet.android.eiskalt.common.VersionCheckManager
import de.felsernet.android.eiskalt.databinding.ActivityMainBinding
import de.felsernet.android.eiskalt.household.ChangesDialogFragment
import de.felsernet.android.eiskalt.household.Household
import de.felsernet.android.eiskalt.household.HouseholdRepository
import de.felsernet.android.eiskalt.household.HouseholdState
import de.felsernet.android.eiskalt.household.HouseholdSwitchDialogFragment
import de.felsernet.android.eiskalt.household.InviteDialogFragment
import de.felsernet.android.eiskalt.log.AppLog
import de.felsernet.android.eiskalt.log.LogDialogFragment
import de.felsernet.android.eiskalt.log.LogMenuIndicator
import de.felsernet.android.eiskalt.settings.AboutDialogFragment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var navController: NavController
    private lateinit var binding: ActivityMainBinding
    private lateinit var versionCheckManager: VersionCheckManager
    private lateinit var logMenuIndicator: LogMenuIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        // draw behind transparent system bars on all Android versions (enforced since Android 15),
        // the layouts keep their content out of the bars with fitsSystemWindows
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize version check manager
        versionCheckManager = VersionCheckManager(this)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        // with FragmentContainerView the NavController has to be taken from the NavHostFragment
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
        navController = navHostFragment.navController
        appBarConfiguration = AppBarConfiguration(navController.graph)
        setupActionBarWithNavController(navController, appBarConfiguration)

        AuthManager.authError.observe(this) { error ->
            Snackbar.make(binding.root, error, Snackbar.LENGTH_LONG).show()
        }

        // Load the household of the user after signing in (the lists wait for it), then clean up
        // the expired invites of the user's households,
        // and the invites for the user, forget them after signing out.
        // Not again when the activity is recreated (e.g. rotated) with an active household: loading
        // sets the state to Loading, the screens still loading their data would lose the household.
        AuthManager.authState.observe(this) { authState ->
            if (authState is AuthManager.AuthState.Authenticated) {
                if (HouseholdRepository.state.value is HouseholdState.Active)
                    return@observe
                lifecycleScope.launch {
                    HouseholdRepository.loadActiveHousehold()
                    HouseholdRepository.deleteExpiredInvites()
                }
                lifecycleScope.launch { HouseholdRepository.loadMyInvites() }
            } else {
                HouseholdRepository.reset()
                PendingWrites.clear()
            }
        }

        // "Switch household" is only shown with more than one household;
        // let the user choose one if none is chosen on this device yet,
        // but only after the open invites (accepting one makes the new household the active one)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                HouseholdRepository.state.collect { state ->
                    invalidateOptionsMenu()
                    if (state is HouseholdState.Choose && !invitesPending())
                        HouseholdSwitchDialogFragment.show(supportFragmentManager)
                    // only online, see loadChangesSinceLastVisit
                    if (state is HouseholdState.Active && NetworkMonitor.isOnline.value)
                        showChangesSinceLastVisit(state.household)
                }
            }
        }

        // Show the invites for the user (independent of the active household), one after the other,
        // unless the user chose "Later" (then InviteDialogFragment shows the choice, if needed)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                HouseholdRepository.myInvites.collect {
                    // "Invitations (N)" in the menu
                    invalidateOptionsMenu()
                    if (invitesPending())
                        InviteDialogFragment.show(supportFragmentManager)
                    else if (HouseholdRepository.state.value is HouseholdState.Choose)
                        HouseholdSwitchDialogFragment.show(supportFragmentManager)
                }
            }
        }

        // Update the offline banner and watermark when the online state or the own changes
        // not synced yet change; tapping the banner lists these changes
        binding.offlineBanner.setOnClickListener {
            PendingWritesDialogFragment().show(supportFragmentManager, PendingWritesDialogFragment.TAG)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                NetworkMonitor.isOnline
                    .combine(PendingWrites.entries) { online, entries -> updateOfflineBanner(online, entries) }
                    .collect()
            }
        }

        // Show an indicator on the menu while there are unseen errors in the log
        logMenuIndicator = LogMenuIndicator(this, binding.toolbar)
        logMenuIndicator.attach()

        // Check for updates on startup
        versionCheckManager.checkForUpdates(this)

        AuthManager.signInWithGoogle(this)
    }

    // while offline: the banner below the toolbar (with the number of own changes not synced yet)
    // and the watermark behind the content
    private fun updateOfflineBanner(online: Boolean, pendingWrites: List<PendingWrites.Entry>) {
        binding.offlineBanner.isVisible = !online
        binding.contentMain.offlineWatermark.isVisible = !online
        val pending = pendingWrites.count { !it.failed }
        binding.offlineBanner.text = if (pending > 0)
            resources.getQuantityString(R.plurals.offline_banner_pending, pending, pending)
        else
            getString(R.string.offline_banner)
    }

    // only additional information: an error is just logged
    private fun showChangesSinceLastVisit(household: Household) {
        lifecycleScope.launch {
            try {
                val changes = HouseholdRepository.loadChangesSinceLastVisit(household)
                // "Changes since last visit" in the menu
                invalidateOptionsMenu()
                // not after the activity was stopped meanwhile (showing would fail)
                if (changes != null && changes.changes.isNotEmpty() && !supportFragmentManager.isStateSaved)
                    ChangesDialogFragment.show(supportFragmentManager)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.e("household", "Failed to load the changes since the last visit", e)
            }
        }
    }

    // open invites the user has not postponed with "Later"
    private fun invitesPending() =
        HouseholdRepository.myInvites.value.isNotEmpty() && !HouseholdRepository.invitesPostponed

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        // Handle version check result
        versionCheckManager.onActivityResult(requestCode, resultCode, data)

        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        logMenuIndicator.updateMenu(menu)
        menu.findItem(R.id.action_household)?.isVisible = HouseholdRepository.activeHousehold != null
        menu.findItem(R.id.action_changes)?.isVisible = HouseholdRepository.changesSinceLastVisit != null
        val inviteCount = HouseholdRepository.myInvites.value.size
        menu.findItem(R.id.action_invites)?.apply {
            isVisible = inviteCount > 0
            title = getString(R.string.action_invites_count, inviteCount)
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        return when (item.itemId) {
            R.id.action_relogin -> {
                AuthManager.reconnect(this)
                true
            }
            R.id.action_invites -> {
                InviteDialogFragment.show(supportFragmentManager)
                true
            }
            R.id.action_household -> {
                navController.navigate(R.id.HouseholdFragment)
                true
            }
            R.id.action_changes -> {
                ChangesDialogFragment.show(supportFragmentManager)
                true
            }
            R.id.action_groups -> {
                navController.navigate(R.id.GroupListFragment)
                true
            }
            R.id.action_db_statistics -> {
                navController.navigate(R.id.DbStatisticsFragment)
                true
            }
            R.id.action_log -> {
                LogDialogFragment().show(supportFragmentManager, LogDialogFragment.TAG)
                true
            }
            R.id.action_settings -> {
                navController.navigate(R.id.SettingsFragment)
                true
            }
            R.id.action_about -> {
                AboutDialogFragment().show(supportFragmentManager, AboutDialogFragment.TAG)
                true
            }
            R.id.action_exit -> {
                finishAndRemoveTask()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // the up arrow behaves like back, so e.g. the details screens save their changes
    // (they handle back themselves, the navigation handles it everywhere else)
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

}
