package org.rsmod.api.player.scene

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.game.region.Region
import org.rsmod.game.region.zone.RegionZoneFlag
import org.rsmod.map.CoordGrid

class SceneWindowTest {
    @Test
    fun `view maps source to its destination level`() {
        val window =
            SceneWindow(
                name = "test",
                flag = RegionZoneFlag.Flag1,
                blocks =
                    listOf(
                        SceneBlock(
                            sourceX = 0,
                            sourceZ = 0,
                            zoneWidth = 1,
                            zoneLength = 1,
                            destX = 0,
                            destZ = 0,
                            rotation = 0,
                        ),
                        SceneBlock(
                            sourceX = 0,
                            sourceZ = 1,
                            zoneWidth = 1,
                            zoneLength = 1,
                            destX = 0,
                            destZ = 2,
                            rotation = 0,
                            destLevel = 1,
                        ),
                    ),
                views =
                    mapOf(
                        "default" to
                            SceneWindowView(
                                name = "default",
                                buildCenterX = 6,
                                buildCenterZ = 6,
                                transformOffsetX = 0,
                                transformOffsetZ = 0,
                                sourceBase = CoordGrid(0, 0, 0),
                                rotation = 0,
                            ),
                        "basement" to
                            SceneWindowView(
                                name = "basement",
                                buildCenterX = 6,
                                buildCenterZ = 6,
                                transformOffsetX = 0,
                                transformOffsetZ = 1,
                                sourceBase = CoordGrid(0, 0, 0),
                                rotation = 0,
                            ),
                    ),
                defaultView = "default",
            )
        val region =
            Region(
                southWest = CoordGrid(0, 0, 0),
                northEast = CoordGrid(127, 127, 3),
                uid = 0,
                slot = 0,
            )

        assertEquals(CoordGrid(0, 0, 0), window.toWorld(region, window.view(), CoordGrid(0, 0, 0)))
        assertEquals(
            CoordGrid(0, 16, 1),
            window.toWorld(region, window.view("basement"), CoordGrid(0, 8, 0)),
        )
    }
}
