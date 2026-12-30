package eu.kanade.presentation.more.settings.screen.about

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AboutTelemetryTest {

    @Test
    fun `resolveAboutBuildMetadata maps debug channel`() {
        val metadata = resolveAboutBuildMetadata(
            isDebug = true,
            isNightly = false,
            isFoss = false,
            versionName = "0.21.3",
            versionCode = 39,
            commitSha = "a1b2c3d",
            commitCount = "1428",
        )

        metadata shouldBe AboutBuildMetadata(
            channelLabel = "Debug",
            versionLine = "Debug a1b2c3d",
            releaseTag = "a1b2c3d",
            commitSha = "a1b2c3d",
        )
    }

    @Test
    fun `resolveAboutBuildMetadata prioritizes debug over nightly and foss`() {
        val metadata = resolveAboutBuildMetadata(
            isDebug = true,
            isNightly = true,
            isFoss = true,
            versionName = "0.21.3",
            versionCode = 39,
            commitSha = "deadbeef",
            commitCount = "1428",
        )

        metadata.channelLabel shouldBe "Debug"
        metadata.versionLine shouldBe "Debug deadbeef"
        metadata.releaseTag shouldBe "deadbeef"
    }

    @Test
    fun `resolveAboutBuildMetadata maps nightly channel`() {
        val metadata = resolveAboutBuildMetadata(
            isDebug = false,
            isNightly = true,
            isFoss = false,
            versionName = "0.21.3",
            versionCode = 39,
            commitSha = "a1b2c3d",
            commitCount = "1428",
        )

        metadata shouldBe AboutBuildMetadata(
            channelLabel = "Nightly",
            versionLine = "r1428 (39)",
            releaseTag = "r1428",
            commitSha = "a1b2c3d",
        )
    }

    @Test
    fun `resolveAboutBuildMetadata maps foss channel`() {
        val metadata = resolveAboutBuildMetadata(
            isDebug = false,
            isNightly = false,
            isFoss = true,
            versionName = "0.21.3",
            versionCode = 39,
            commitSha = "a1b2c3d",
            commitCount = "1428",
        )

        metadata shouldBe AboutBuildMetadata(
            channelLabel = "FOSS",
            versionLine = "v0.21.3 (39)",
            releaseTag = "v0.21.3",
            commitSha = "a1b2c3d",
        )
    }

    @Test
    fun `resolveAboutBuildMetadata maps stable channel`() {
        val metadata = resolveAboutBuildMetadata(
            isDebug = false,
            isNightly = false,
            isFoss = false,
            versionName = "0.21.3",
            versionCode = 39,
            commitSha = "a1b2c3d",
            commitCount = "1428",
        )

        metadata shouldBe AboutBuildMetadata(
            channelLabel = "Stable",
            versionLine = "v0.21.3 (39)",
            releaseTag = "v0.21.3",
            commitSha = "a1b2c3d",
        )
    }

    @Test
    fun `resolveAboutUpdateState maps all update outcomes`() {
        resolveAboutUpdateState(AboutUpdateOutcome.NewUpdate) shouldBe AboutUpdateState.Idle
        resolveAboutUpdateState(AboutUpdateOutcome.NoNewUpdate) shouldBe AboutUpdateState.UpToDate
        resolveAboutUpdateState(AboutUpdateOutcome.OsTooOld) shouldBe AboutUpdateState.OsTooOld
        resolveAboutUpdateState(AboutUpdateOutcome.Error) shouldBe AboutUpdateState.Error
    }

    @Test
    fun `shouldShowWhatsNew hides on debug and shows on release channels`() {
        shouldShowWhatsNew(isDebug = true) shouldBe false
        shouldShowWhatsNew(isDebug = false) shouldBe true
    }
}
