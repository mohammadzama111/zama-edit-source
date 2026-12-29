package com.zama.edit

import com.zama.edit.data.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    private fun info(code: Int, url: String) =
        UpdateChecker.Info(versionCode = code, versionName = "x", apkUrl = url, notes = "")

    @Test
    fun newerVersionWithFileOffersUpdate() {
        val r = UpdateChecker.decide(info(20, "https://example.com/a.apk"), currentVersionCode = 18)
        assertTrue(r is UpdateChecker.Result.Available)
        assertEquals(20, (r as UpdateChecker.Result.Available).info.versionCode)
    }

    @Test
    fun sameOrOlderVersionIsUpToDate() {
        assertTrue(UpdateChecker.decide(info(18, "https://example.com/a.apk"), 18) is UpdateChecker.Result.UpToDate)
        assertTrue(UpdateChecker.decide(info(17, "https://example.com/a.apk"), 18) is UpdateChecker.Result.UpToDate)
    }

    @Test
    fun newerVersionWithoutFileIsNotOfferedAsInstallable() {
        assertTrue(UpdateChecker.decide(info(20, ""), 18) is UpdateChecker.Result.Failed)
    }

    @Test
    fun unreadableManifestFailsInsteadOfClaimingUpToDate() {
        assertTrue(UpdateChecker.decide(null, 18) is UpdateChecker.Result.Failed)
        assertEquals(null, UpdateChecker.parse("not json"))
        assertEquals(20, UpdateChecker.parse("{\"versionCode\":20,\"versionName\":\"0.4.0\",\"apkUrl\":\"u\",\"notes\":\"n\"}")?.versionCode)
    }
}
