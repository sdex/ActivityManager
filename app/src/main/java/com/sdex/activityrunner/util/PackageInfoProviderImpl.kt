package com.sdex.activityrunner.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.db.cache.ApplicationModel
import com.sdex.activityrunner.util.PackageInfoProvider.Companion.getVersionCodeCompat
import timber.log.Timber
import java.io.File

class PackageInfoProviderImpl(
    context: Context,
) : PackageInfoProvider {

    private val packageManager = context.packageManager

    override fun getApplication(packageName: String): ApplicationModel? = try {
        val packageInfo = getPackageInfo(packageName)
        val applicationInfo = packageInfo.applicationInfo
        val isSystemApp = applicationInfo != null &&
            (applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isEnabled = applicationInfo != null && applicationInfo.enabled
        val activities = getActivities(packageInfo)
        val activitiesCount = activities.size
        val exportedActivitiesCount = activities.count { it.exported }

        ApplicationModel(
            packageName = packageName,
            name = getApplicationName(packageInfo),
            activitiesCount = activitiesCount,
            exportedActivitiesCount = exportedActivitiesCount,
            system = isSystemApp,
            enabled = isEnabled,
            versionCode = packageInfo.getVersionCodeCompat(),
            versionName = packageInfo.versionName ?: "",
            updateTime = packageInfo.lastUpdateTime,
            installTime = packageInfo.firstInstallTime,
            installerPackage = getInstallerPackage(packageName),
        )
    } catch (e: Exception) {
        Timber.e(e, "Failed to process: $packageName")
        null
    }

    override fun getActivities(packageName: String): List<ActivityModel> {
        val packageInfo = try {
            getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        } catch (_: Exception) {
            // the system could not list them, e.g. too many for one call
            val archiveInfo = getPackageArchiveInfo(packageManager, packageName)
            val isAppEnabled = archiveInfo.applicationInfo?.enabled == true
            return archiveInfo.activities.toActivityModels { isAppEnabled && it.isEnabledNow() }
        }
        return getActivities(packageInfo)
    }

    override fun getAllActivities(packageName: String): List<ActivityModel> = try {
        // without the flag the system leaves out everything that is disabled
        val allActivities = getPackageInfo(
            packageName,
            PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS,
        ).activities
        val enabledActivities = getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            .activities.orEmpty()
            .mapTo(HashSet()) { it.name }
        allActivities.toActivityModels { it.name in enabledActivities }
    } catch (e: Exception) {
        Timber.w(e, "Failed to get all activities: $packageName")
        getActivities(packageName)
    }

    fun getActivities(packageInfo: PackageInfo): List<ActivityModel> {
        val applicationInfo = packageInfo.applicationInfo
            ?: return emptyList()
        return if (applicationInfo.enabled) {
            // the system leaves out disabled activities, so the rest are enabled,
            // whatever the manifest declares
            packageInfo.activities.toActivityModels { true }
        } else {
            // the system lists none for a disabled app, and none of them can run
            getPackageArchiveInfo(packageManager, packageInfo.packageName)
                .activities.toActivityModels { false }
        }
    }

    override fun getInstalledPackages(): List<String> {
        val packages = if (isAndroidT()) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            packageManager.getInstalledPackages(0)
        }
        val intent = Intent(Intent.ACTION_MAIN)
        return packages
            .map { it.packageName }
            .ifEmpty { // fallback if getInstalledPackages fails
                val intentActivities = if (isAndroidT()) {
                    packageManager.queryIntentActivities(
                        intent,
                        PackageManager.ResolveInfoFlags.of(0),
                    )
                } else {
                    packageManager.queryIntentActivities(intent, 0)
                }
                intentActivities.map { it.activityInfo.applicationInfo.packageName }
            }
    }

    override fun getPackageInfo(packageName: String): PackageInfo {
        return try {
            getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        } catch (_: Exception) {
            getPackageArchiveInfo(packageManager, packageName)
        }
    }

    private fun getPackageInfo(packageName: String, flags: Int): PackageInfo =
        if (isAndroidT()) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(flags.toLong()),
            )
        } else {
            packageManager.getPackageInfo(packageName, flags)
        }

    fun getPublicSourceDir(packageName: String): String? {
        val packageInfo = getPackageInfo(packageName)
        return packageInfo.applicationInfo?.publicSourceDir
    }

    private fun getApplicationName(packageInfo: PackageInfo): String {
        val applicationInfo = packageInfo.applicationInfo
        return if (applicationInfo != null) {
            packageManager.getApplicationLabel(applicationInfo).toString()
        } else {
            packageInfo.packageName
        }
    }

    override fun getResourcesForApplication(packageName: String): Resources {
        return packageManager.getResourcesForApplication(packageName)
    }

    override fun getChangedPackages(lastSequenceNumber: Int): ChangedPackages? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            packageManager.getChangedPackages(lastSequenceNumber)?.let {
                ChangedPackages(
                    sequenceNumber = it.sequenceNumber,
                    packageNames = it.packageNames.toList(),
                )
            }
        } else {
            null
        }

    private fun getPackageArchiveInfo(pm: PackageManager, packageName: String): PackageInfo {
        try {
            val info = if (isAndroidT()) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
                )
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_META_DATA)
            }
            val applicationInfo = info.applicationInfo
                ?: throw IllegalStateException("ApplicationInfo is null")
            val archiveInfo = getPackageArchiveActivities(pm, applicationInfo)
            info.activities = archiveInfo?.activities
            return info
        } catch (e: Exception) {
            throw e
        }
    }

    private fun getPackageArchiveActivities(
        pm: PackageManager,
        applicationInfo: ApplicationInfo,
    ): PackageInfo? {
        val file = File(applicationInfo.publicSourceDir)
        return if (isAndroidT()) {
            pm.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()),
            )
        } else {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_ACTIVITIES)
        }
    }

    private fun isAndroidT() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Some applications have the same activity listed more than once, the lists need unique ones.
     */
    private fun Array<ActivityInfo>?.toActivityModels(
        isEnabled: (ActivityInfo) -> Boolean,
    ): List<ActivityModel> =
        orEmpty().distinctBy { it.name }.map { it.toActivityModel(isEnabled(it)) }

    /** The state of an activity of an enabled app, for one the system did not list itself. */
    private fun ActivityInfo.isEnabledNow(): Boolean = try {
        when (packageManager.getComponentEnabledSetting(ComponentName(packageName, name))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> enabled
            else -> false
        }
    } catch (e: Exception) {
        Timber.w(e, "Failed to get the state of $packageName/$name")
        enabled
    }

    private fun ActivityInfo.toActivityModel(enabled: Boolean) = ActivityModel(
        name = name.split(".").last(),
        packageName = packageName,
        className = name,
        label = loadLabel(packageManager).toString(),
        exported = exported,
        enabled = enabled,
        permission = permission?.ifEmpty { null },
    )

    private fun getInstallerPackage(packageName: String): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstallerPackageName(packageName)
        }
    } catch (_: Exception) {
        null
    }
}

data class ChangedPackages(
    val sequenceNumber: Int,
    val packageNames: List<String>,
)
