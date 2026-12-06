package eu.kanade.presentation.more.settings.screen.about

data class AboutBuildMetadata(
    val channelLabel: String,
    val versionLine: String,
    val releaseTag: String,
    val commitSha: String,
)

enum class AboutUpdateState {
    Idle,
    Checking,
    UpToDate,
    OsTooOld,
    Error,
}

enum class AboutUpdateOutcome {
    NewUpdate,
    NoNewUpdate,
    OsTooOld,
    Error,
}

fun resolveAboutBuildMetadata(
    isDebug: Boolean,
    isNightly: Boolean,
    isFoss: Boolean,
    versionName: String,
    versionCode: Int,
    commitSha: String,
    commitCount: String,
): AboutBuildMetadata {
    return when {
        isDebug -> AboutBuildMetadata(
            channelLabel = "Debug",
            versionLine = "Debug $commitSha",
            releaseTag = commitSha,
            commitSha = commitSha,
        )
        isNightly -> AboutBuildMetadata(
            channelLabel = "Nightly",
            versionLine = "r$commitCount ($versionCode)",
            releaseTag = "r$commitCount",
            commitSha = commitSha,
        )
        isFoss -> AboutBuildMetadata(
            channelLabel = "FOSS",
            versionLine = "v$versionName ($versionCode)",
            releaseTag = "v$versionName",
            commitSha = commitSha,
        )
        else -> AboutBuildMetadata(
            channelLabel = "Stable",
            versionLine = "v$versionName ($versionCode)",
            releaseTag = "v$versionName",
            commitSha = commitSha,
        )
    }
}

fun resolveAboutUpdateState(outcome: AboutUpdateOutcome): AboutUpdateState {
    return when (outcome) {
        AboutUpdateOutcome.NewUpdate -> AboutUpdateState.Idle
        AboutUpdateOutcome.NoNewUpdate -> AboutUpdateState.UpToDate
        AboutUpdateOutcome.OsTooOld -> AboutUpdateState.OsTooOld
        AboutUpdateOutcome.Error -> AboutUpdateState.Error
    }
}

fun shouldShowWhatsNew(isDebug: Boolean): Boolean = !isDebug
