package org.rsmod.content.quest.area.alkharid.templeoftheeye

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.api.player.scene.SceneCell
import org.rsmod.api.player.scene.SceneWindow
import org.rsmod.map.zone.ZoneKey

class TempleOfTheEyeSceneTest {
    @Test
    fun `montage packs non-overlapping windows`() {
        val montage = TempleOfTheEyeScene.Montage
        assertEquals(6, montage.windows.size)

        val occupied = mutableSetOf<SceneCell>()
        for (window in montage.windows.values) {
            for (cell in window.zones().keys) {
                assertTrue(
                    occupied.add(cell),
                    "Scene window tables overlap at $cell (window=${window.name})",
                )
            }
        }
    }

    @Test
    fun `content zones are present in each window`() {
        assertSourcePresent(TempleOfTheEyeScene.TOWER, 3102, 9570)
        assertSourcePresent(TempleOfTheEyeScene.ARRIVAL, 2399, 5637)
        assertSourcePresent(TempleOfTheEyeScene.TEMPLE, 2399, 5639)
        assertSourcePresent(TempleOfTheEyeScene.VISION, 2400, 5738)
        assertSourcePresent(TempleOfTheEyeScene.VISION, 2399, 5667)
        assertSourcePresent(TempleOfTheEyeScene.RIFT, 2399, 5687)
        assertSourcePresent(TempleOfTheEyeScene.TUTORIAL, 2463, 5733)
    }

    @Test
    fun `vision window keeps both destination levels`() {
        val zones = TempleOfTheEyeScene.VISION.zones()
        assertEquals(234, zones.size)
        assertEquals(117, zones.keys.count { it.level == 0 })
        assertEquals(117, zones.keys.count { it.level == 1 })
    }

    private fun assertSourcePresent(window: SceneWindow, x: Int, z: Int) {
        val zone = ZoneKey(x shr 3, z shr 3, 0)
        assertTrue(
            window.zones().values.any { it.normalZone() == zone },
            "Missing source zone $zone for ${window.name}",
        )
    }
}
